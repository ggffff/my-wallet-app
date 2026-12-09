package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.ActivationCodeRecord
import com.example.data.model.SubscriptionPlanType
import com.example.data.model.SubscriptionSnapshotState
import com.example.data.model.SubscriptionStatusValue
import com.example.data.model.SubscriptionTimeUtils
import com.example.data.model.UserSubscription
import com.example.util.SubscriptionConfig
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Locale

class SubscriptionValidationException(message: String) : Exception(message)

class SubscriptionRepository(
    private val context: Context,
    private val db: FirebaseFirestore = resolveFirestore(context)
) {
    private val auth = Firebase.auth
    private val cachePrefs by lazy {
        context.getSharedPreferences("wallet_subscription_cache", Context.MODE_PRIVATE)
    }

    companion object {
        private const val TAG = "SubscriptionRepo"
        private const val SUB_COLLECTION = "subscription"
        private const val SUB_DOC_ID = "current"
        private const val CODES_COLLECTION = "activation_codes"
        private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
        private const val CLOCK_SKEW_BUFFER_MS = 5_000L

        @Volatile
        private var cachedFirestore: FirebaseFirestore? = null

        private fun resolveFirestore(context: Context): FirebaseFirestore {
            cachedFirestore?.let { return it }
            return try {
                val dbName = context.getString(R.string.firestore_database_id)
                val instance = if (dbName.isNotBlank()) {
                    FirebaseFirestore.getInstance(dbName)
                } else {
                    FirebaseFirestore.getInstance()
                }
                cachedFirestore = instance
                instance
            } catch (e: Exception) {
                Log.e(TAG, "Failed to resolve named Firestore instance", e)
                FirebaseFirestore.getInstance()
            }
        }
    }

    private fun subscriptionDocRef(uid: String) =
        db.collection("users").document(uid).collection(SUB_COLLECTION).document(SUB_DOC_ID)

    fun currentVerifiedEmail(): String? {
        val user = auth.currentUser ?: return null
        return user.email?.trim()?.takeIf { it.isNotBlank() }
    }

    fun isCurrentUserVerifiedGoogle(): Boolean {
        val user = auth.currentUser ?: return false
        return !user.email.isNullOrBlank() && user.isEmailVerified
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        val email = user.email?.trim()?.lowercase(Locale.US) ?: return false
        return user.isEmailVerified && email == SubscriptionConfig.ADMIN_EMAIL.lowercase(Locale.US)
    }

    fun observeSubscription(userId: String?): Flow<SubscriptionSnapshotState> {
        if (userId.isNullOrBlank() || userId == "guest_local") {
            return flowOf(
                SubscriptionSnapshotState(
                    isLoading = false,
                    isGuest = true,
                    subscription = null
                )
            )
        }

        return callbackFlow {
            val cached = readCachedSubscription(userId)
            val cachedOffset = cachePrefs.getLong("offset_$userId", 0L)
            if (cached != null) {
                trySend(
                    SubscriptionSnapshotState(
                        isLoading = false,
                        isGuest = false,
                        isFromCache = true,
                        subscription = cached,
                        serverClockOffsetMillis = cachedOffset
                    )
                )
            } else {
                trySend(SubscriptionSnapshotState(isLoading = true, isGuest = false))
            }

            val docRef = subscriptionDocRef(userId)
            val registration = docRef.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, docRef.path)
                    val fallback = readCachedSubscription(userId)
                    trySend(
                        SubscriptionSnapshotState(
                            isLoading = false,
                            isGuest = false,
                            isFromCache = true,
                            subscription = fallback,
                            serverClockOffsetMillis = cachePrefs.getLong("offset_$userId", 0L),
                            errorMessage = error.localizedMessage
                        )
                    )
                    return@addSnapshotListener
                }

                if (snapshot == null || !snapshot.exists()) {
                    trySend(
                        SubscriptionSnapshotState(
                            isLoading = false,
                            isGuest = false,
                            isFromCache = snapshot?.metadata?.isFromCache ?: false,
                            subscription = readCachedSubscription(userId),
                            serverClockOffsetMillis = cachePrefs.getLong("offset_$userId", 0L)
                        )
                    )
                    return@addSnapshotListener
                }

                val parsed = parseSubscription(snapshot, userId)
                val isServerConfirmed = !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()
                val offset = if (isServerConfirmed) {
                    val serverTs = parsed.lastSyncedAt ?: parsed.updatedAt ?: parsed.activatedAt ?: parsed.trialStartedAt
                    val computed = serverTs?.toDate()?.time?.let { serverMs ->
                        serverMs - System.currentTimeMillis()
                    } ?: cachePrefs.getLong("offset_$userId", 0L)
                    cachePrefs.edit().putLong("offset_$userId", computed).apply()
                    computed
                } else {
                    cachePrefs.getLong("offset_$userId", 0L)
                }

                if (parsed.expiresAtMillis > 0L) {
                    writeCachedSubscription(userId, parsed)
                }

                trySend(
                    SubscriptionSnapshotState(
                        isLoading = false,
                        isGuest = false,
                        isFromCache = snapshot.metadata.isFromCache,
                        subscription = parsed,
                        serverClockOffsetMillis = offset
                    )
                )
            }

            awaitClose { registration.remove() }
        }.flowOn(Dispatchers.Default)
    }

    /**
     * Ensures a new Google user receives their one-time 7-Day Free Trial ONLY if no subscription
     * document exists on the Firebase server yet. Never resets or overwrites an existing expiration.
     */
    suspend fun ensureTrialInitializedIfNew(): Result<UserSubscription?> {
        val user = auth.currentUser ?: return Result.success(null)
        val uid = user.uid
        val docRef = subscriptionDocRef(uid)
        return try {
            val serverSnap = try {
                docRef.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Offline fallback check; do NOT create a trial blindly when offline to avoid collisions
                val localSnap = runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
                if (localSnap != null && localSnap.exists()) {
                    return Result.success(parseSubscription(localSnap, uid))
                }
                return Result.success(readCachedSubscription(uid))
            }

            if (serverSnap.exists()) {
                val existing = parseSubscription(serverSnap, uid)
                writeCachedSubscription(uid, existing)

                // Sync server clock without ever touching trialStartedAt, planType, or expiresAt
                val syncPayload = hashMapOf<String, Any>(
                    "lastSyncedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runCatching { docRef.update(syncPayload).await() }
                Result.success(existing)
            } else {
                val nowMillis = System.currentTimeMillis()
                val trialExpiresAt = Timestamp(
                    Date(nowMillis + (SubscriptionConfig.FREE_TRIAL_DAYS * MILLIS_PER_DAY) - CLOCK_SKEW_BUFFER_MS)
                )
                val email = user.email?.trim()?.lowercase(Locale.US) ?: ""
                val createPayload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "email" to email,
                    "planType" to SubscriptionPlanType.FREE_TRIAL.name,
                    "status" to SubscriptionStatusValue.ACTIVE.name,
                    "trialUsed" to true,
                    "durationDays" to SubscriptionConfig.FREE_TRIAL_DAYS,
                    "trialStartedAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to trialExpiresAt,
                    "lastSyncedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
                val createdSnap = docRef.get(Source.SERVER).await()
                val created = parseSubscription(createdSnap, uid)
                writeCachedSubscription(uid, created)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Forces a fresh Firebase server read & server clock sync without touching subscription expiration.
     */
    suspend fun refreshFromServer(): Result<UserSubscription?> {
        val user = auth.currentUser
            ?: return Result.failure(SubscriptionValidationException("Please sign in with Google first."))
        val uid = user.uid
        val docRef = subscriptionDocRef(uid)
        return try {
            val serverSnap = docRef.get(Source.SERVER).await()
            if (!serverSnap.exists()) {
                return ensureTrialInitializedIfNew()
            }
            docRef.update(
                mapOf(
                    "lastSyncedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val refreshed = docRef.get(Source.SERVER).await()
            val parsed = parseSubscription(refreshed, uid)
            val serverMs = (parsed.lastSyncedAt ?: parsed.updatedAt)?.toDate()?.time
            if (serverMs != null) {
                val offset = serverMs - System.currentTimeMillis()
                cachePrefs.edit().putLong("offset_$uid", offset).apply()
            }
            writeCachedSubscription(uid, parsed)
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Atomically validates and redeems a unique one-time activation code locked to the signed-in
     * user's verified Gmail account, upgrading them to 1-Year Premium (365 days).
     */
    suspend fun redeemActivationCode(rawCode: String): Result<UserSubscription> {
        val user = auth.currentUser
            ?: return Result.failure(SubscriptionValidationException("Please sign in with your Google account first."))
        val email = user.email?.trim()?.lowercase(Locale.US)
        if (email.isNullOrBlank() || !user.isEmailVerified) {
            return Result.failure(
                SubscriptionValidationException("A verified Gmail account is required to activate Premium.")
            )
        }

        val normalizedCode = SubscriptionTimeUtils.normalizeActivationCode(rawCode)
        if (!SubscriptionTimeUtils.isValidActivationCodeFormat(normalizedCode)) {
            return Result.failure(
                SubscriptionValidationException("Enter a valid activation code (e.g., MW-YR26-XXXX-XXXX).")
            )
        }

        val uid = user.uid
        val codeRef = db.collection(CODES_COLLECTION).document(normalizedCode)
        val subRef = subscriptionDocRef(uid)

        return try {
            db.runTransaction { txn ->
                val codeSnap = txn.get(codeRef)
                if (!codeSnap.exists()) {
                    throw SubscriptionValidationException("Invalid activation code. Please check and try again.")
                }

                val isUsed = codeSnap.getBoolean("isUsed") == true
                if (isUsed) {
                    throw SubscriptionValidationException("This activation code has already been redeemed.")
                }

                val allowedEmail = codeSnap.getString("allowedEmail")?.trim()?.lowercase(Locale.US) ?: ""
                if (allowedEmail != email) {
                    throw SubscriptionValidationException(
                        "This activation code is locked to $allowedEmail, not $email."
                    )
                }

                val planType = codeSnap.getString("planType") ?: ""
                val durationDays = (codeSnap.getLong("durationDays") ?: 0L).toInt()
                if (planType != SubscriptionPlanType.PREMIUM_YEARLY.name || durationDays != SubscriptionConfig.YEARLY_DURATION_DAYS) {
                    throw SubscriptionValidationException("Activation code plan configuration is invalid.")
                }

                val subSnap = txn.get(subRef)
                val nowMs = System.currentTimeMillis() + cachePrefs.getLong("offset_$uid", 0L)
                val yearlyExpiresAt = Timestamp(
                    Date(nowMs + (SubscriptionConfig.YEARLY_DURATION_DAYS * MILLIS_PER_DAY) - CLOCK_SKEW_BUFFER_MS)
                )

                txn.update(
                    codeRef,
                    mapOf(
                        "isUsed" to true,
                        "usedByUid" to uid,
                        "usedByEmail" to email,
                        "usedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (subSnap.exists()) {
                    txn.update(
                        subRef,
                        mapOf(
                            "email" to email,
                            "planType" to SubscriptionPlanType.PREMIUM_YEARLY.name,
                            "status" to SubscriptionStatusValue.ACTIVE.name,
                            "durationDays" to SubscriptionConfig.YEARLY_DURATION_DAYS,
                            "activationCode" to normalizedCode,
                            "activatedAt" to FieldValue.serverTimestamp(),
                            "expiresAt" to yearlyExpiresAt,
                            "lastSyncedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    txn.set(
                        subRef,
                        hashMapOf<String, Any>(
                            "userId" to uid,
                            "email" to email,
                            "planType" to SubscriptionPlanType.PREMIUM_YEARLY.name,
                            "status" to SubscriptionStatusValue.ACTIVE.name,
                            "trialUsed" to true,
                            "durationDays" to SubscriptionConfig.YEARLY_DURATION_DAYS,
                            "activationCode" to normalizedCode,
                            "trialStartedAt" to FieldValue.serverTimestamp(),
                            "activatedAt" to FieldValue.serverTimestamp(),
                            "expiresAt" to yearlyExpiresAt,
                            "lastSyncedAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

            val updatedSnap = subRef.get(Source.SERVER).await()
            val updatedSub = parseSubscription(updatedSnap, uid)
            writeCachedSubscription(uid, updatedSub)
            Result.success(updatedSub)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SubscriptionValidationException) {
            Result.failure(e)
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.WRITE, codeRef.path)
            val friendly = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Verification failed: this code does not exist, was already used, or is locked to another verified Gmail account."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Network unavailable. Please connect to the internet to validate your activation code."
                else -> e.localizedMessage ?: "Failed to validate activation code."
            }
            Result.failure(SubscriptionValidationException(friendly))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, codeRef.path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only helper (enforced on Firebase server by firestore.rules isAdmin()) to issue a
     * unique one-time Gmail-locked activation code for WhatsApp manual subscribers.
     */
    suspend fun issueActivationCodeForEmail(targetGmail: String): Result<ActivationCodeRecord> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SubscriptionValidationException("Only the verified admin account can issue codes."))
        }
        val cleanEmail = targetGmail.trim().lowercase(Locale.US)
        if (!cleanEmail.contains("@") || cleanEmail.length < 5) {
            return Result.failure(SubscriptionValidationException("Please enter a valid Gmail address."))
        }
        val generatedCode = SubscriptionTimeUtils.generateUniqueActivationCode()
        val codeRef = db.collection(CODES_COLLECTION).document(generatedCode)
        return try {
            val payload = hashMapOf<String, Any>(
                "code" to generatedCode,
                "allowedEmail" to cleanEmail,
                "planType" to SubscriptionPlanType.PREMIUM_YEARLY.name,
                "durationDays" to SubscriptionConfig.YEARLY_DURATION_DAYS,
                "isUsed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            codeRef.set(payload).await()
            Result.success(
                ActivationCodeRecord(
                    code = generatedCode,
                    allowedEmail = cleanEmail,
                    planType = SubscriptionPlanType.PREMIUM_YEARLY.name,
                    durationDays = SubscriptionConfig.YEARLY_DURATION_DAYS,
                    used = false,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, codeRef.path)
            Result.failure(e)
        }
    }

    fun observeAdminIssuedCodes(): Flow<List<ActivationCodeRecord>> {
        if (!isCurrentUserAdmin()) return flowOf(emptyList())
        return callbackFlow {
            val colRef = db.collection(CODES_COLLECTION)
            val registration = colRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, colRef.path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    val code = doc.getString("code") ?: doc.id
                    val allowedEmail = doc.getString("allowedEmail") ?: return@mapNotNull null
                    ActivationCodeRecord(
                        code = code,
                        allowedEmail = allowedEmail,
                        planType = doc.getString("planType") ?: SubscriptionPlanType.PREMIUM_YEARLY.name,
                        durationDays = (doc.getLong("durationDays") ?: 365L).toInt(),
                        used = doc.getBoolean("isUsed") == true,
                        usedByEmail = doc.getString("usedByEmail") ?: "",
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    )
                }?.sortedByDescending { it.createdAtMillis } ?: emptyList()
                trySend(items)
            }
            awaitClose { registration.remove() }
        }.flowOn(Dispatchers.Default)
    }

    private fun parseSubscription(snapshot: DocumentSnapshot, uid: String): UserSubscription {
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        return UserSubscription(
            userId = snapshot.getString("userId") ?: uid,
            email = snapshot.getString("email") ?: "",
            planType = snapshot.getString("planType") ?: SubscriptionPlanType.FREE_TRIAL.name,
            status = snapshot.getString("status") ?: SubscriptionStatusValue.ACTIVE.name,
            trialUsed = snapshot.getBoolean("trialUsed") ?: true,
            durationDays = (snapshot.getLong("durationDays") ?: SubscriptionConfig.FREE_TRIAL_DAYS.toLong()).toInt(),
            activationCode = snapshot.getString("activationCode") ?: "",
            trialStartedAt = snapshot.getTimestamp("trialStartedAt", est),
            activatedAt = snapshot.getTimestamp("activatedAt", est),
            expiresAt = snapshot.getTimestamp("expiresAt", est),
            lastSyncedAt = snapshot.getTimestamp("lastSyncedAt", est),
            createdAt = snapshot.getTimestamp("createdAt", est),
            updatedAt = snapshot.getTimestamp("updatedAt", est)
        )
    }

    private fun writeCachedSubscription(uid: String, sub: UserSubscription) {
        cachePrefs.edit()
            .putString("plan_$uid", sub.planType)
            .putString("status_$uid", sub.status)
            .putString("email_$uid", sub.email)
            .putString("code_$uid", sub.activationCode)
            .putInt("days_$uid", sub.durationDays)
            .putBoolean("trialUsed_$uid", sub.trialUsed)
            .putLong("trialStart_$uid", sub.trialStartedAt?.toDate()?.time ?: 0L)
            .putLong("activatedAt_$uid", sub.activatedAt?.toDate()?.time ?: 0L)
            .putLong("expiresAt_$uid", sub.expiresAtMillis)
            .apply()
    }

    private fun readCachedSubscription(uid: String): UserSubscription? {
        val exp = cachePrefs.getLong("expiresAt_$uid", 0L)
        if (exp <= 0L) return null
        val trialStart = cachePrefs.getLong("trialStart_$uid", 0L)
        val activatedAt = cachePrefs.getLong("activatedAt_$uid", 0L)
        return UserSubscription(
            userId = uid,
            email = cachePrefs.getString("email_$uid", "") ?: "",
            planType = cachePrefs.getString("plan_$uid", SubscriptionPlanType.FREE_TRIAL.name)
                ?: SubscriptionPlanType.FREE_TRIAL.name,
            status = cachePrefs.getString("status_$uid", SubscriptionStatusValue.ACTIVE.name)
                ?: SubscriptionStatusValue.ACTIVE.name,
            trialUsed = cachePrefs.getBoolean("trialUsed_$uid", true),
            durationDays = cachePrefs.getInt("days_$uid", SubscriptionConfig.FREE_TRIAL_DAYS),
            activationCode = cachePrefs.getString("code_$uid", "") ?: "",
            trialStartedAt = if (trialStart > 0L) Timestamp(Date(trialStart)) else null,
            activatedAt = if (activatedAt > 0L) Timestamp(Date(activatedAt)) else null,
            expiresAt = Timestamp(Date(exp))
        )
    }
}
