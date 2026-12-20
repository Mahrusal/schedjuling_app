package com.example.messaging

import com.example.data.local.ReminderChannel

data class ReminderDispatchRequest(
    val logId: Long,
    val recipientName: String,
    val recipientTarget: String,
    val isSelf: Boolean,
    val channel: ReminderChannel,
    val eventTitle: String,
    val scheduledForMillis: Long,
    val messageBody: String,
    val consentVerified: Boolean
)

sealed class DispatchResult {
    data class ScheduledLocal(val triggerAtMillis: Long) : DispatchResult()
    data class NotifiedImmediately(val notificationId: Int) : DispatchResult()
    data class OpenedExternalApp(val appName: String, val note: String? = null) : DispatchResult()
    data class CopiedFallback(val reason: String) : DispatchResult()
    data class SentViaCloudProxy(val providerMessageId: String) : DispatchResult()
    data class NotConfigured(val providerName: String, val message: String) : DispatchResult()
    data class Failed(val reason: String) : DispatchResult()
}

data class GatewayAvailability(
    val channel: ReminderChannel,
    val isAvailable: Boolean,
    val modeLabel: String,
    val detail: String
)

interface ReminderDeliveryGateway {
    val channel: ReminderChannel
    fun checkAvailability(): GatewayAvailability
    suspend fun dispatch(request: ReminderDispatchRequest): DispatchResult
}
