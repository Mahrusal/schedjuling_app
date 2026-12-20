package com.example.messaging

import com.example.data.local.MessageTemplateStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReminderMessageParams(
    val recipientName: String,
    val isSelf: Boolean,
    val senderName: String,
    val eventTitle: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long? = null,
    val location: String = "",
    val notes: String = "",
    val customNote: String = "",
    val style: MessageTemplateStyle = MessageTemplateStyle.CONCISE
)

object ReminderMessageBuilder {

    fun formatDate(millis: Long): String =
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date(millis))

    fun formatTime(millis: Long): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))

    fun formatShortDateTime(millis: Long): String =
        SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(millis))

    fun formatDateTimeRange(startMillis: Long, endMillis: Long?): String {
        val date = formatDate(startMillis)
        val start = formatTime(startMillis)
        return if (endMillis != null && endMillis > startMillis) {
            "$date, $start - ${formatTime(endMillis)}"
        } else {
            "$date at $start"
        }
    }

    fun build(params: ReminderMessageParams): String {
        val firstName = params.recipientName.trim().substringBefore(" ").ifEmpty { "there" }
        val dateStr = formatDate(params.startTimeMillis)
        val timeStr = if (params.endTimeMillis != null && params.endTimeMillis > params.startTimeMillis) {
            "${formatTime(params.startTimeMillis)} – ${formatTime(params.endTimeMillis)}"
        } else {
            formatTime(params.startTimeMillis)
        }
        val locationLine = params.location.trim().takeIf { it.isNotEmpty() }?.let { "Location: $it" }
        val combinedNotes = listOf(params.notes.trim(), params.customNote.trim())
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        val notesLine = combinedNotes.takeIf { it.isNotEmpty() }?.let { "Notes: $it" }

        if (params.isSelf) {
            return buildString {
                appendLine("Personal Reminder: ${params.eventTitle}")
                appendLine("Date: $dateStr")
                appendLine("Time: $timeStr")
                locationLine?.let { appendLine(it) }
                notesLine?.let { appendLine(it) }
            }.trim()
        }

        return when (params.style) {
            MessageTemplateStyle.CONCISE -> buildString {
                appendLine("Hi $firstName, quick reminder for:")
                appendLine()
                appendLine("*${params.eventTitle}*")
                appendLine("Date: $dateStr")
                appendLine("Time: $timeStr")
                locationLine?.let { appendLine(it) }
                notesLine?.let { appendLine(it) }
                appendLine()
                append("Sent via ${params.senderName} • DayFlow")
            }.trim()

            MessageTemplateStyle.FORMAL -> buildString {
                appendLine("Hello ${params.recipientName.trim().ifEmpty { "there" }},")
                appendLine()
                appendLine("This is a friendly reminder regarding our upcoming schedule:")
                appendLine()
                appendLine("Event: ${params.eventTitle}")
                appendLine("Date: $dateStr")
                appendLine("Time: $timeStr")
                locationLine?.let { appendLine(it) }
                notesLine?.let { appendLine(it) }
                appendLine()
                appendLine("Please let me know if any adjustment is needed.")
                append("Best regards,\n${params.senderName}")
            }.trim()

            MessageTemplateStyle.WARM -> buildString {
                appendLine("Hey $firstName!")
                appendLine()
                appendLine("Just a quick heads-up so we don't miss ${params.eventTitle}:")
                appendLine("Date: $dateStr")
                appendLine("Time: $timeStr")
                locationLine?.let { appendLine(it) }
                notesLine?.let { appendLine(it) }
                appendLine()
                append("Looking forward to catching up — ${params.senderName}")
            }.trim()
        }
    }
}
