package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.util.SubscriptionConfig
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SubscriptionPlanType {
    FREE_TRIAL,
    PREMIUM_YEARLY;

    companion object {
        fun fromRaw(raw: String?): SubscriptionPlanType {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FREE_TRIAL
        }
    }
}

enum class SubscriptionStatusValue {
    ACTIVE,
    EXPIRED;

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatusValue {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXPIRED
        }
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class UserSubscription(
    val userId: String = "",
    val email: String = "",
    val planType: String = SubscriptionPlanType.FREE_TRIAL.name,
    val status: String = SubscriptionStatusValue.ACTIVE.name,
    val trialUsed: Boolean = false,
    val durationDays: Int = SubscriptionConfig.FREE_TRIAL_DAYS,
    val activationCode: String = "",
    @ServerTimestamp val trialStartedAt: Timestamp? = null,
    @ServerTimestamp val activatedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val lastSyncedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedPlanType: SubscriptionPlanType
        get() = SubscriptionPlanType.fromRaw(planType)

    val expiresAtMillis: Long
        get() = expiresAt?.toDate()?.time ?: 0L

    val startedAtMillis: Long
        get() = when (resolvedPlanType) {
            SubscriptionPlanType.PREMIUM_YEARLY -> activatedAt?.toDate()?.time ?: trialStartedAt?.toDate()?.time ?: 0L
            SubscriptionPlanType.FREE_TRIAL -> trialStartedAt?.toDate()?.time ?: createdAt?.toDate()?.time ?: 0L
        }
}

@Immutable
data class ActivationCodeRecord(
    val code: String = "",
    val allowedEmail: String = "",
    val planType: String = SubscriptionPlanType.PREMIUM_YEARLY.name,
    val durationDays: Int = SubscriptionConfig.YEARLY_DURATION_DAYS,
    val used: Boolean = false,
    val usedByEmail: String = "",
    val createdAtMillis: Long = 0L
)

@Immutable
data class SubscriptionSnapshotState(
    val isLoading: Boolean = true,
    val isGuest: Boolean = false,
    val isFromCache: Boolean = false,
    val subscription: UserSubscription? = null,
    val serverClockOffsetMillis: Long = 0L,
    val errorMessage: String? = null
) {
    fun trustedCurrentTimeMillis(deviceNowMillis: Long = System.currentTimeMillis()): Long {
        val synced = deviceNowMillis + serverClockOffsetMillis
        val floor = maxOf(
            subscription?.trialStartedAt?.toDate()?.time ?: 0L,
            subscription?.activatedAt?.toDate()?.time ?: 0L,
            subscription?.lastSyncedAt?.toDate()?.time ?: 0L
        )
        return maxOf(synced, floor)
    }

    fun isCurrentlyActive(deviceNowMillis: Long = System.currentTimeMillis()): Boolean {
        val sub = subscription ?: return false
        val exp = sub.expiresAtMillis
        return exp > trustedCurrentTimeMillis(deviceNowMillis)
    }

    /**
     * Guest sessions never get unlimited access and clear all data on exit.
     * Signed-in Gmail users get unlimited access while 7-Day Trial or 1-Year Premium is active;
     * once expired, their existing data stays saved in Firestore but new additions are capped.
     */
    fun hasUnlimitedAccess(deviceNowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isGuest) return false
        if (subscription == null) return isLoading
        return isCurrentlyActive(deviceNowMillis)
    }
}

@Immutable
data class CountdownParts(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val totalRemainingMillis: Long,
    val isExpired: Boolean
)

object SubscriptionTimeUtils {
    private val codeRegex = Regex("^[A-Z0-9][A-Z0-9\\-]{5,63}$")
    private val codeCharset = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    fun calculateCountdown(expiresAtMillis: Long, currentTimeMillis: Long): CountdownParts {
        val diff = (expiresAtMillis - currentTimeMillis).coerceAtLeast(0L)
        if (diff <= 0L) {
            return CountdownParts(
                days = 0L,
                hours = 0L,
                minutes = 0L,
                seconds = 0L,
                totalRemainingMillis = 0L,
                isExpired = true
            )
        }
        val totalSeconds = diff / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return CountdownParts(
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            totalRemainingMillis = diff,
            isExpired = false
        )
    }

    fun calculateRemainingProgress(
        startedAtMillis: Long,
        expiresAtMillis: Long,
        currentTimeMillis: Long
    ): Float {
        if (expiresAtMillis <= currentTimeMillis) return 0f
        if (startedAtMillis <= 0L || expiresAtMillis <= startedAtMillis) return 1f
        val total = (expiresAtMillis - startedAtMillis).toDouble()
        val remaining = (expiresAtMillis - currentTimeMillis).toDouble()
        return (remaining / total).toFloat().coerceIn(0f, 1f)
    }

    fun formatExactDateTime(epochMillis: Long, locale: Locale = Locale.US): String {
        if (epochMillis <= 0L) return "Not Available"
        val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm:ss a z", locale)
        return formatter.format(Date(epochMillis))
    }

    fun normalizeActivationCode(input: String): String {
        return input.trim().uppercase(Locale.US)
    }

    fun isValidActivationCodeFormat(code: String): Boolean {
        return codeRegex.matches(code)
    }

    fun generateUniqueActivationCode(): String {
        fun block(length: Int): String = buildString(length) {
            repeat(length) {
                append(codeCharset[secureRandom.nextInt(codeCharset.length)])
            }
        }
        return "MW-YR26-${block(4)}-${block(4)}"
    }
}
