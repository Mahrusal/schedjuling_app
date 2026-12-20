package com.example.messaging

import com.example.data.local.ReminderChannel
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Contract for a future server-side HTTPS proxy that owns Meta WhatsApp Business Cloud API
 * credentials (access tokens, phone number IDs, approved message templates).
 *
 * SECURITY RULE: Never store WhatsApp Cloud API tokens or Telegram Bot tokens in this Android app.
 */
data class CloudProxyReminderPayload(
    val recipientTarget: String,
    val recipientName: String,
    val eventTitle: String,
    val scheduledForIso: String,
    val messageBody: String,
    val consentRecorded: Boolean,
    val clientRequestId: String
)

data class CloudProxyResponse(
    val accepted: Boolean,
    val providerMessageId: String? = null,
    val errorMessage: String? = null
)

interface WhatsAppCloudProxyApi {
    @POST("v1/reminders/whatsapp")
    suspend fun sendTemplateReminder(@Body payload: CloudProxyReminderPayload): CloudProxyResponse
}

interface TelegramBotProxyApi {
    @POST("v1/reminders/telegram")
    suspend fun sendBotReminder(@Body payload: CloudProxyReminderPayload): CloudProxyResponse
}

/**
 * Modular gateway adapter prepared for WhatsApp Business Cloud API via a user-hosted backend proxy.
 * Zero secrets are stored on-device.
 */
class WhatsAppCloudProxyGateway(
    private val proxyBaseUrlProvider: () -> String
) : ReminderDeliveryGateway {
    override val channel: ReminderChannel = ReminderChannel.WHATSAPP

    override fun checkAvailability(): GatewayAvailability {
        val url = proxyBaseUrlProvider().trim()
        val configured = ReminderPolicyGuard.isValidHttpsProxyUrl(url)
        return GatewayAvailability(
            channel = channel,
            isAvailable = configured,
            modeLabel = if (configured) "Proxy URL Ready" else "Backend Proxy Not Configured",
            detail = if (configured) {
                "Configured for $url (server-side token custody)."
            } else {
                "Optional future mode: deploy an HTTPS proxy holding your Meta Cloud API token. Current sends use WhatsApp intents."
            }
        )
    }

    override suspend fun dispatch(request: ReminderDispatchRequest): DispatchResult {
        val url = proxyBaseUrlProvider().trim()
        if (!ReminderPolicyGuard.isValidHttpsProxyUrl(url)) {
            return DispatchResult.NotConfigured(
                providerName = "WhatsApp Business Cloud API",
                message = "No HTTPS backend proxy configured. Use manual WhatsApp intent confirmation or connect your server-side relay."
            )
        }
        return DispatchResult.NotConfigured(
            providerName = "WhatsApp Business Cloud API",
            message = "Proxy endpoint saved ($url). Complete server-side Meta template signing and OAuth before enabling automated dispatch."
        )
    }
}

/**
 * Modular gateway adapter prepared for Telegram Bot API via a user-hosted backend proxy.
 * Zero bot tokens are stored on-device.
 */
class TelegramBotProxyGateway(
    private val proxyBaseUrlProvider: () -> String
) : ReminderDeliveryGateway {
    override val channel: ReminderChannel = ReminderChannel.TELEGRAM

    override fun checkAvailability(): GatewayAvailability {
        val url = proxyBaseUrlProvider().trim()
        val configured = ReminderPolicyGuard.isValidHttpsProxyUrl(url)
        return GatewayAvailability(
            channel = channel,
            isAvailable = configured,
            modeLabel = if (configured) "Proxy URL Ready" else "Backend Proxy Not Configured",
            detail = if (configured) {
                "Configured for $url (server-side bot token custody)."
            } else {
                "Optional future mode: deploy an HTTPS proxy holding your Telegram Bot token. Current sends use Telegram intents."
            }
        )
    }

    override suspend fun dispatch(request: ReminderDispatchRequest): DispatchResult {
        val url = proxyBaseUrlProvider().trim()
        if (!ReminderPolicyGuard.isValidHttpsProxyUrl(url)) {
            return DispatchResult.NotConfigured(
                providerName = "Telegram Bot API",
                message = "No HTTPS backend proxy configured. Use manual Telegram intent confirmation or connect your server-side relay."
            )
        }
        return DispatchResult.NotConfigured(
            providerName = "Telegram Bot API",
            message = "Proxy endpoint saved ($url). Enable authenticated relay on your backend to deliver automated Bot API messages."
        )
    }
}
