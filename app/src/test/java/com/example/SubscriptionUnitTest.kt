package com.example

import com.example.data.model.SubscriptionPlanType
import com.example.data.model.SubscriptionSnapshotState
import com.example.data.model.SubscriptionStatusValue
import com.example.data.model.SubscriptionTimeUtils
import com.example.data.model.UserSubscription
import com.example.util.AppLanguage
import com.example.util.LimitedFeatureType
import com.example.util.StringKeys
import com.example.util.SubscriptionConfig
import com.example.util.getString
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Date
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class SubscriptionUnitTest {

    @Test
    fun calculateCountdown_splitsDaysHoursMinutesSecondsAccurately() {
        val now = 1_700_000_000_000L
        // 6 days, 23 hours, 59 minutes, 42 seconds
        val deltaMillis =
            (6L * 86_400L + 23L * 3_600L + 59L * 60L + 42L) * 1_000L
        val countdown = SubscriptionTimeUtils.calculateCountdown(
            expiresAtMillis = now + deltaMillis,
            currentTimeMillis = now
        )

        assertFalse(countdown.isExpired)
        assertEquals(6L, countdown.days)
        assertEquals(23L, countdown.hours)
        assertEquals(59L, countdown.minutes)
        assertEquals(42L, countdown.seconds)
    }

    @Test
    fun calculateCountdown_clampsToZeroWhenExpired() {
        val now = 1_700_000_000_000L
        val countdown = SubscriptionTimeUtils.calculateCountdown(
            expiresAtMillis = now - 60_000L,
            currentTimeMillis = now
        )

        assertTrue(countdown.isExpired)
        assertEquals(0L, countdown.days)
        assertEquals(0L, countdown.hours)
        assertEquals(0L, countdown.minutes)
        assertEquals(0L, countdown.seconds)
        assertEquals(0L, countdown.totalRemainingMillis)
    }

    @Test
    fun calculateRemainingProgress_returnsExpectedRatio() {
        val start = 1_000_000L
        val end = 5_000_000L
        val mid = 3_000_000L

        assertEquals(0.5f, SubscriptionTimeUtils.calculateRemainingProgress(start, end, mid), 0.001f)
        assertEquals(0.0f, SubscriptionTimeUtils.calculateRemainingProgress(start, end, end + 100L), 0.001f)
    }

    @Test
    fun formatExactDateTime_formatsValidAndMissingTimestamps() {
        assertEquals("Not Available", SubscriptionTimeUtils.formatExactDateTime(0L))
        val formatted = SubscriptionTimeUtils.formatExactDateTime(1_735_689_600_000L, Locale.US)
        assertTrue(formatted.contains("at"))
        assertTrue(formatted.isNotBlank())
    }

    @Test
    fun activationCodeUtils_normalizeValidateAndGenerate() {
        assertEquals("MW-YR26-ABCD-1234", SubscriptionTimeUtils.normalizeActivationCode("  mw-yr26-abcd-1234 "))
        assertTrue(SubscriptionTimeUtils.isValidActivationCodeFormat("MW-YR26-ABCD-2345"))
        assertFalse(SubscriptionTimeUtils.isValidActivationCodeFormat("BAD"))
        assertFalse(SubscriptionTimeUtils.isValidActivationCodeFormat("MW YR26 ABCD"))

        val code1 = SubscriptionTimeUtils.generateUniqueActivationCode()
        val code2 = SubscriptionTimeUtils.generateUniqueActivationCode()
        assertTrue(SubscriptionTimeUtils.isValidActivationCodeFormat(code1))
        assertTrue(code1.startsWith("MW-YR26-"))
        assertNotEquals(code1, code2)
    }

    @Test
    fun trustedCurrentTimeMillis_protectsAgainstDeviceClockRollback() {
        val serverStartMillis = 1_750_000_000_000L
        val serverExpiresMillis = serverStartMillis + 7L * 86_400_000L
        val sub = UserSubscription(
            userId = "user123",
            email = "user@gmail.com",
            planType = SubscriptionPlanType.FREE_TRIAL.name,
            status = SubscriptionStatusValue.ACTIVE.name,
            trialUsed = true,
            durationDays = 7,
            trialStartedAt = Timestamp(Date(serverStartMillis)),
            lastSyncedAt = Timestamp(Date(serverStartMillis + 3_600_000L)),
            expiresAt = Timestamp(Date(serverExpiresMillis))
        )
        val snapshot = SubscriptionSnapshotState(
            isLoading = false,
            isGuest = false,
            subscription = sub,
            serverClockOffsetMillis = 0L
        )

        // Simulate user rolling device clock back by 30 days
        val rolledBackNow = serverStartMillis - 30L * 86_400_000L
        val trustedNow = snapshot.trustedCurrentTimeMillis(rolledBackNow)

        assertTrue(trustedNow >= serverStartMillis + 3_600_000L)
        assertTrue(snapshot.isCurrentlyActive(rolledBackNow))
    }

    @Test
    fun whatsappConfig_rejectsPlaceholderAndFormatsMessage() {
        assertFalse(SubscriptionConfig.isWhatsAppConfigured("[INSERT YOUR WHATSAPP NUMBER]"))
        assertFalse(SubscriptionConfig.isWhatsAppConfigured("+88017XXXXXXXX"))
        assertTrue(SubscriptionConfig.isWhatsAppConfigured("+8801712345678"))
        assertEquals("8801712345678", SubscriptionConfig.normalizedWhatsAppDigits("+8801712345678"))

        val message = SubscriptionConfig.buildWhatsAppSubscriptionMessage("alice@gmail.com", "uid_1")
        assertTrue(message.contains("alice@gmail.com"))
        assertTrue(message.contains("৳49 ONLY"))
        assertTrue(message.contains("1-Year Premium"))

        assertTrue(SubscriptionConfig.isWhatsAppConfigured())
        assertEquals("8801688749740", SubscriptionConfig.normalizedWhatsAppDigits())

        val uri = SubscriptionConfig.buildWhatsAppUri("alice@gmail.com", "uid_1")
        assertEquals("https", uri.scheme)
        assertEquals("wa.me", uri.host)
        assertEquals("/8801688749740", uri.path)
    }

    @Test
    fun englishLocalization_returnsEnglishSubscriptionLabels() {
        assertEquals("Premium Membership", getString(StringKeys.PREMIUM_MEMBERSHIP, AppLanguage.ENGLISH))
        assertEquals("Subscription Status", getString(StringKeys.SUBSCRIPTION_STATUS, AppLanguage.ENGLISH))
        assertEquals(7, SubscriptionConfig.FREE_TRIAL_DAYS)
        assertEquals(49, SubscriptionConfig.YEARLY_PRICE_BDT)
        assertEquals(365, SubscriptionConfig.YEARLY_DURATION_DAYS)
    }

    @Test
    fun hasUnlimitedAccess_distinguishesGuestExpiredTrialAndActivePlans() {
        val now = 1_750_000_000_000L

        val guestState = SubscriptionSnapshotState(
            isLoading = false,
            isGuest = true,
            subscription = null
        )
        assertFalse(guestState.hasUnlimitedAccess(now))

        val expiredSub = UserSubscription(
            userId = "u1",
            email = "u1@gmail.com",
            planType = SubscriptionPlanType.FREE_TRIAL.name,
            status = SubscriptionStatusValue.EXPIRED.name,
            trialUsed = true,
            durationDays = 7,
            trialStartedAt = Timestamp(Date(now - 10L * 86_400_000L)),
            expiresAt = Timestamp(Date(now - 3L * 86_400_000L))
        )
        val expiredState = SubscriptionSnapshotState(
            isLoading = false,
            isGuest = false,
            subscription = expiredSub
        )
        assertFalse(expiredState.hasUnlimitedAccess(now))

        val activeTrialState = SubscriptionSnapshotState(
            isLoading = false,
            isGuest = false,
            subscription = expiredSub.copy(
                status = SubscriptionStatusValue.ACTIVE.name,
                expiresAt = Timestamp(Date(now + 4L * 86_400_000L))
            )
        )
        assertTrue(activeTrialState.hasUnlimitedAccess(now))

        val activeYearlyState = SubscriptionSnapshotState(
            isLoading = false,
            isGuest = false,
            subscription = expiredSub.copy(
                planType = SubscriptionPlanType.PREMIUM_YEARLY.name,
                status = SubscriptionStatusValue.ACTIVE.name,
                durationDays = 365,
                expiresAt = Timestamp(Date(now + 365L * 86_400_000L))
            )
        )
        assertTrue(activeYearlyState.hasUnlimitedAccess(now))
    }

    @Test
    fun freeTierLimits_areConfiguredForAllEntryTypes() {
        assertEquals(SubscriptionConfig.MAX_FREE_ACCOUNTS, LimitedFeatureType.ACCOUNTS.limit)
        assertEquals(SubscriptionConfig.MAX_FREE_TRANSACTIONS, LimitedFeatureType.TRANSACTIONS.limit)
        assertEquals(SubscriptionConfig.MAX_FREE_GOALS, LimitedFeatureType.GOALS.limit)
        assertEquals(SubscriptionConfig.MAX_FREE_BILLS, LimitedFeatureType.BILLS.limit)
        assertEquals(SubscriptionConfig.MAX_FREE_DEBTS, LimitedFeatureType.DEBTS.limit)
        assertEquals(SubscriptionConfig.MAX_FREE_HABITS, LimitedFeatureType.HABITS.limit)
    }
}
