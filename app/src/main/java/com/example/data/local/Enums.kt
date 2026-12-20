package com.example.data.local

enum class ContactCategory(val label: String) {
    TEAM("Team"),
    CLIENT("Client"),
    VENDOR("Vendor"),
    FAMILY("Family"),
    FRIEND("Friend"),
    OTHER("Other")
}

enum class ReminderChannel(val label: String, val shortLabel: String) {
    PERSONAL_NOTIFICATION("Local Notification", "Personal"),
    WHATSAPP("WhatsApp", "WhatsApp"),
    TELEGRAM("Telegram", "Telegram")
}

enum class ReminderStatus(val label: String) {
    PENDING("Pending"),
    SCHEDULED("Scheduled"),
    DRAFT_OPENED("Draft Opened"),
    SENT_MANUAL("Sent (Manual)"),
    DELIVERED_LOCAL("Notified"),
    FAILED("Action Needed"),
    CANCELLED("Cancelled")
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

enum class ScheduleCategory(val label: String) {
    MEETING("Meeting"),
    DEADLINE("Deadline"),
    SITE_VISIT("Visit"),
    CALL("Call"),
    PERSONAL("Personal")
}

enum class MessageTemplateStyle(val label: String, val description: String) {
    CONCISE("Concise", "Quick, scannable meeting details"),
    FORMAL("Professional", "Polite structured reminder for clients"),
    WARM("Friendly", "Conversational tone for team or family")
}

enum class DeliveryBackendMode(val label: String) {
    LOCAL_INTENT("On-Device Intents & Notifications"),
    WHATSAPP_CLOUD_PROXY("WhatsApp Cloud API (Backend Proxy)"),
    TELEGRAM_BOT_PROXY("Telegram Bot API (Backend Proxy)")
}
