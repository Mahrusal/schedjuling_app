package com.example

import com.example.data.local.ContactCategory
import com.example.data.local.MessageTemplateStyle
import com.example.data.local.ReminderChannel
import com.example.data.local.ReminderContactEntity
import com.example.data.local.TaskEntity
import com.example.messaging.PolicyCheckResult
import com.example.messaging.ReminderMessageBuilder
import com.example.messaging.ReminderMessageParams
import com.example.messaging.ReminderPolicyGuard
import com.example.ui.DayFlowUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayFlowLogicTest {

    @Test
    fun `message builder includes title, location, notes, and recipient greeting`() {
        val message = ReminderMessageBuilder.build(
            ReminderMessageParams(
                recipientName = "Maya Lin",
                isSelf = false,
                senderName = "Alex Morgan",
                eventTitle = "Q2 Launch Readiness Review",
                startTimeMillis = 1735689600000L,
                endTimeMillis = 1735693200000L,
                location = "Studio Room B",
                notes = "Review release checklist",
                customNote = "Bring QA summary",
                style = MessageTemplateStyle.CONCISE
            )
        )
        assertTrue(message.contains("Hi Maya"))
        assertTrue(message.contains("Q2 Launch Readiness Review"))
        assertTrue(message.contains("Studio Room B"))
        assertTrue(message.contains("Review release checklist"))
        assertTrue(message.contains("Bring QA summary"))
        assertTrue(message.contains("Alex Morgan"))
    }

    @Test
    fun `policy guard requires consent for external WhatsApp reminder`() {
        val contactWithoutConsent = ReminderContactEntity(
            name = "Rina Patel",
            whatsappNumber = "+6281234567890",
            category = ContactCategory.VENDOR,
            hasConsent = false
        )
        val result = ReminderPolicyGuard.validateRecipient(
            contact = contactWithoutConsent,
            isSelf = false,
            channel = ReminderChannel.WHATSAPP,
            requireConsentConfirmation = true
        )
        assertTrue(result is PolicyCheckResult.WarningNeedsConsent)
    }

    @Test
    fun `policy guard allows self local notification without consent flag`() {
        val result = ReminderPolicyGuard.validateRecipient(
            contact = null,
            isSelf = true,
            channel = ReminderChannel.PERSONAL_NOTIFICATION,
            requireConsentConfirmation = true
        )
        assertEquals(PolicyCheckResult.Allowed, result)
    }

    @Test
    fun `policy guard blocks invalid proxy URL and detects leaked secret markers`() {
        assertFalse(ReminderPolicyGuard.isValidHttpsProxyUrl("http://insecure.example.com"))
        assertFalse(ReminderPolicyGuard.isValidHttpsProxyUrl("https://api.example.com?token=abc"))
        assertTrue(ReminderPolicyGuard.isValidHttpsProxyUrl("https://api.example.com/"))
        assertTrue(ReminderPolicyGuard.containsPotentialSecret("Bearer eyJhbGciOi"))
    }

    @Test
    fun `contact entity normalizes WhatsApp digits and Telegram handle`() {
        val contact = ReminderContactEntity(
            name = "Maya Lin",
            whatsappNumber = "+1 (555) 014-8821",
            telegramUsername = "@mayalin_pm"
        )
        assertEquals("15550148821", contact.normalizedWhatsappDigits)
        assertEquals("mayalin_pm", contact.normalizedTelegramHandle)
        assertEquals("@mayalin_pm", contact.telegramDisplay)
        assertTrue(contact.hasWhatsApp)
        assertTrue(contact.hasTelegram)
    }

    @Test
    fun `ui state computes task completion rate accurately`() {
        val state = DayFlowUiState(
            tasks = listOf(
                TaskEntity(title = "T1", isCompleted = true),
                TaskEntity(title = "T2", isCompleted = true),
                TaskEntity(title = "T3", isCompleted = false),
                TaskEntity(title = "T4", isCompleted = false)
            )
        )
        assertEquals(2, state.completedTasksCount)
        assertEquals(2, state.pendingTasksCount)
        assertEquals(0.5f, state.taskCompletionRate, 0.001f)
    }
}
