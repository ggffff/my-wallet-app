package com.example.util

import android.net.Uri

/**
 * Central configuration for My Wallet Premium Membership.
 */
object SubscriptionConfig {
    const val WHATSAPP_NUMBER = "+8801688749740"

    const val YEARLY_PRICE_BDT = 49
    const val YEARLY_PRICE_DISPLAY = "৳49 ONLY"
    const val YEARLY_DURATION_DAYS = 365
    const val FREE_TRIAL_DAYS = 7

    // Free / Expired tier limits (saved in Gmail account, capped until Trial or 1-Year Premium is active)
    const val MAX_FREE_ACCOUNTS = 2
    const val MAX_FREE_TRANSACTIONS = 10
    const val MAX_FREE_GOALS = 2
    const val MAX_FREE_BILLS = 2
    const val MAX_FREE_DEBTS = 2
    const val MAX_FREE_HABITS = 2

    /**
     * Verified owner email authorized on Firebase server rules to issue activation codes.
     */
    const val ADMIN_EMAIL = "nasiruddinsifat40@gmail.com"

    fun isWhatsAppConfigured(number: String = WHATSAPP_NUMBER): Boolean {
        if (number.contains("INSERT", ignoreCase = true) || number.contains("X", ignoreCase = true)) {
            return false
        }
        val digits = number.filter { it.isDigit() }
        return digits.length >= 8
    }

    fun normalizedWhatsAppDigits(number: String = WHATSAPP_NUMBER): String {
        return number.filter { it.isDigit() }
    }

    fun buildWhatsAppSubscriptionMessage(email: String, uid: String): String {
        val safeEmail = email.ifBlank { "Not signed in" }
        val safeUid = uid.ifBlank { "N/A" }
        return buildString {
            appendLine("Hello My Wallet Support,")
            appendLine("I want to subscribe to 1-Year Premium ($YEARLY_PRICE_DISPLAY).")
            appendLine("Verified Gmail: $safeEmail")
            appendLine("Account ID: $safeUid")
            append("Please send payment instructions and my one-time activation code.")
        }
    }

    fun buildWhatsAppUri(email: String, uid: String, number: String = WHATSAPP_NUMBER): Uri {
        val digits = normalizedWhatsAppDigits(number)
        val encodedText = Uri.encode(buildWhatsAppSubscriptionMessage(email, uid))
        return Uri.parse("https://wa.me/$digits?text=$encodedText")
    }
}

enum class LimitedFeatureType(val limit: Int) {
    ACCOUNTS(SubscriptionConfig.MAX_FREE_ACCOUNTS),
    TRANSACTIONS(SubscriptionConfig.MAX_FREE_TRANSACTIONS),
    GOALS(SubscriptionConfig.MAX_FREE_GOALS),
    BILLS(SubscriptionConfig.MAX_FREE_BILLS),
    DEBTS(SubscriptionConfig.MAX_FREE_DEBTS),
    HABITS(SubscriptionConfig.MAX_FREE_HABITS)
}
