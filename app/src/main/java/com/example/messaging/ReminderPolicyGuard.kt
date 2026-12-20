package com.example.messaging

import com.example.data.local.ReminderChannel
import com.example.data.local.ReminderContactEntity

sealed class PolicyCheckResult {
    data object Allowed : PolicyCheckResult()
    data class WarningNeedsConsent(val reason: String) : PolicyCheckResult()
    data class Blocked(val reason: String) : PolicyCheckResult()
}

object ReminderPolicyGuard {

    fun validateRecipient(
        contact: ReminderContactEntity?,
        isSelf: Boolean,
        channel: ReminderChannel,
        requireConsentConfirmation: Boolean
    ): PolicyCheckResult {
        if (channel == ReminderChannel.PERSONAL_NOTIFICATION || isSelf) {
            return PolicyCheckResult.Allowed
        }
        if (contact == null) {
            return PolicyCheckResult.Blocked("Contact details are missing. Select a valid contact before sending.")
        }
        when (channel) {
            ReminderChannel.WHATSAPP -> {
                if (!contact.hasWhatsApp) {
                    return PolicyCheckResult.Blocked("${contact.name} has no valid WhatsApp phone number saved.")
                }
            }
            ReminderChannel.TELEGRAM -> {
                if (!contact.hasTelegram) {
                    return PolicyCheckResult.Blocked("${contact.name} has no Telegram username or chat ID saved.")
                }
            }
            ReminderChannel.PERSONAL_NOTIFICATION -> Unit
        }
        if (requireConsentConfirmation && !contact.hasConsent) {
            return PolicyCheckResult.WarningNeedsConsent(
                "Opt-in consent has not been recorded for ${contact.name}. Respect recipient consent and anti-spam messaging policies before sending."
            )
        }
        return PolicyCheckResult.Allowed
    }

    fun isValidHttpsProxyUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        return trimmed.startsWith("https://") &&
            !trimmed.contains("token=", ignoreCase = true) &&
            !trimmed.contains("apikey=", ignoreCase = true) &&
            !trimmed.contains("secret=", ignoreCase = true)
    }

    fun containsPotentialSecret(text: String): Boolean {
        val lower = text.lowercase()
        val suspiciousMarkers = listOf("eaag", "bot_token", "bearer ", "sk-", "xoxb-")
        return suspiciousMarkers.any { lower.contains(it) }
    }
}
