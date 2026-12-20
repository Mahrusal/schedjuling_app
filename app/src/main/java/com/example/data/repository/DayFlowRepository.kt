package com.example.data.repository

import android.content.Context
import com.example.data.local.ContactCategory
import com.example.data.local.DayFlowDao
import com.example.data.local.MessageTemplateStyle
import com.example.data.local.ReminderChannel
import com.example.data.local.ReminderContactEntity
import com.example.data.local.ReminderLogEntity
import com.example.data.local.ReminderStatus
import com.example.data.local.ScheduleCategory
import com.example.data.local.ScheduleEntity
import com.example.data.local.ScheduleRecipientEntity
import com.example.data.local.ScheduleWithRecipients
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserProfile
import com.example.messaging.DispatchResult
import com.example.messaging.LocalNotificationHelper
import com.example.messaging.MessagingIntents
import com.example.messaging.ReminderMessageBuilder
import com.example.messaging.ReminderMessageParams
import com.example.messaging.TelegramBotProxyGateway
import com.example.messaging.WhatsAppCloudProxyGateway
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Calendar

class DayFlowRepository(
    private val context: Context,
    private val dao: DayFlowDao,
    val preferences: UserPreferencesRepository
) {
    val contacts: Flow<List<ReminderContactEntity>> = dao.observeContacts()
    val tasks: Flow<List<TaskEntity>> = dao.observeTasks()
    val schedulesWithRecipients: Flow<List<ScheduleWithRecipients>> = dao.observeSchedulesWithRecipients()
    val reminderLogs: Flow<List<ReminderLogEntity>> = dao.observeReminderLogs()
    val userProfile: Flow<UserProfile> = preferences.userProfile

    fun whatsAppProxyGateway(baseUrl: String) = WhatsAppCloudProxyGateway { baseUrl }
    fun telegramProxyGateway(baseUrl: String) = TelegramBotProxyGateway { baseUrl }

    suspend fun seedStarterDataIfNeeded() {
        val prefs = preferences.userProfile.first()
        if (prefs.hasSeededInitialData || dao.countContacts() > 0 || dao.countSchedules() > 0) {
            return
        }

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        fun todayAt(hour: Int, minute: Int, dayOffset: Int = 0): Long {
            return Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val contactMaya = dao.insertContact(
            ReminderContactEntity(
                name = "Maya Lin",
                whatsappNumber = "+15550148821",
                telegramUsername = "mayalin_pm",
                category = ContactCategory.TEAM,
                notes = "Product Lead — prefers concise Telegram pings during sprints.",
                hasConsent = true,
                consentNote = "Confirmed opt-in during weekly standup.",
                consentUpdatedAt = now - 86_400_000L * 5
            )
        )
        val contactDavid = dao.insertContact(
            ReminderContactEntity(
                name = "David Okafor",
                whatsappNumber = "+447700900412",
                telegramUsername = "",
                telegramChatId = "84920173",
                category = ContactCategory.CLIENT,
                notes = "Operations Director at Harborline Logistics.",
                hasConsent = true,
                consentNote = "Approved WhatsApp meeting reminders via onboarding email.",
                consentUpdatedAt = now - 86_400_000L * 12
            )
        )
        val contactRina = dao.insertContact(
            ReminderContactEntity(
                name = "Rina Patel",
                whatsappNumber = "+6281234567890",
                telegramUsername = "rinapatel_studio",
                category = ContactCategory.VENDOR,
                notes = "Print & event signage vendor.",
                hasConsent = false,
                consentNote = "Pending explicit confirmation before sending WhatsApp alerts."
            )
        )
        val contactSam = dao.insertContact(
            ReminderContactEntity(
                name = "Sam Rivera",
                whatsappNumber = "+15550193304",
                telegramUsername = "samrivera",
                category = ContactCategory.FAMILY,
                notes = "Evening pickup & weekend plans.",
                hasConsent = true,
                consentNote = "Always happy to receive schedule reminders.",
                consentUpdatedAt = now - 86_400_000L * 20
            )
        )

        val q2Start = todayAt(10, 30, 0)
        val q2End = todayAt(11, 30, 0)
        val q2Id = dao.saveScheduleAndRecipients(
            schedule = ScheduleEntity(
                title = "Q2 Launch Readiness Review",
                category = ScheduleCategory.MEETING,
                startTimeMillis = q2Start,
                endTimeMillis = q2End,
                location = "Studio Room B / Meet Link",
                activityNotes = "Review release checklist, sign off on onboarding copy, and confirm customer rollout timeline.",
                templateStyle = MessageTemplateStyle.CONCISE,
                leadTimeMinutes = 30
            ),
            recipients = listOf(
                ScheduleRecipientEntity(
                    scheduleId = 0,
                    contactId = null,
                    isSelf = true,
                    channel = ReminderChannel.PERSONAL_NOTIFICATION,
                    recipientNameSnapshot = prefs.displayName,
                    recipientTargetSnapshot = "This device",
                    leadTimeMinutes = 30
                ),
                ScheduleRecipientEntity(
                    scheduleId = 0,
                    contactId = contactMaya,
                    isSelf = false,
                    channel = ReminderChannel.TELEGRAM,
                    recipientNameSnapshot = "Maya Lin",
                    recipientTargetSnapshot = "@mayalin_pm",
                    leadTimeMinutes = 30,
                    customNote = "Please bring the QA sign-off summary."
                ),
                ScheduleRecipientEntity(
                    scheduleId = 0,
                    contactId = contactDavid,
                    isSelf = false,
                    channel = ReminderChannel.WHATSAPP,
                    recipientNameSnapshot = "David Okafor",
                    recipientTargetSnapshot = "+447700900412",
                    leadTimeMinutes = 60,
                    customNote = "We will share the pilot rollout slides first."
                )
            )
        )

        val vendorStart = todayAt(15, 0, 0)
        val vendorEnd = todayAt(15, 45, 0)
        val vendorId = dao.saveScheduleAndRecipients(
            schedule = ScheduleEntity(
                title = "Signage Delivery Confirmation",
                category = ScheduleCategory.CALL,
                startTimeMillis = vendorStart,
                endTimeMillis = vendorEnd,
                location = "Phone Call",
                activityNotes = "Verify badge printing count and lobby banner delivery window for Thursday.",
                templateStyle = MessageTemplateStyle.FORMAL,
                leadTimeMinutes = 15
            ),
            recipients = listOf(
                ScheduleRecipientEntity(
                    scheduleId = 0,
                    contactId = contactRina,
                    isSelf = false,
                    channel = ReminderChannel.WHATSAPP,
                    recipientNameSnapshot = "Rina Patel",
                    recipientTargetSnapshot = "+6281234567890",
                    leadTimeMinutes = 15
                )
            )
        )

        val dinnerStart = todayAt(19, 0, 0)
        val dinnerEnd = todayAt(20, 30, 0)
        dao.saveScheduleAndRecipients(
            schedule = ScheduleEntity(
                title = "Family Dinner at Cedar Table",
                category = ScheduleCategory.PERSONAL,
                startTimeMillis = dinnerStart,
                endTimeMillis = dinnerEnd,
                location = "Cedar Table, 420 Oak Ave",
                activityNotes = "Reservation under Alex — patio table requested.",
                templateStyle = MessageTemplateStyle.WARM,
                leadTimeMinutes = 45
            ),
            recipients = listOf(
                ScheduleRecipientEntity(
                    scheduleId = 0,
                    contactId = contactSam,
                    isSelf = false,
                    channel = ReminderChannel.TELEGRAM,
                    recipientNameSnapshot = "Sam Rivera",
                    recipientTargetSnapshot = "@samrivera",
                    leadTimeMinutes = 45
                )
            )
        )

        val sprintDoneStart = todayAt(9, 0, -1)
        val sprintDoneEnd = todayAt(10, 0, -1)
        val doneMeetingId = dao.saveScheduleAndRecipients(
            schedule = ScheduleEntity(
                title = "Client Discovery Workshop",
                category = ScheduleCategory.MEETING,
                startTimeMillis = sprintDoneStart,
                endTimeMillis = sprintDoneEnd,
                location = "Harborline HQ, Floor 4",
                activityNotes = "Mapped daily dispatch workflow and reminder pain points.",
                completionReport = "Aligned on multi-recipient reminder flow, WhatsApp/Telegram consent workflow, and pilot launch date. 2 follow-up actions created.",
                isCompleted = true,
                completedAt = sprintDoneEnd,
                templateStyle = MessageTemplateStyle.FORMAL,
                leadTimeMinutes = 30
            ),
            recipients = listOf(
                ScheduleRecipientEntity(
                    scheduleId = 0,
                    contactId = contactDavid,
                    isSelf = false,
                    channel = ReminderChannel.WHATSAPP,
                    recipientNameSnapshot = "David Okafor",
                    recipientTargetSnapshot = "+447700900412",
                    leadTimeMinutes = 30
                )
            )
        )

        // Starter Tasks & Follow-ups
        dao.insertTask(
            TaskEntity(
                title = "Finalize Q2 launch slide deck",
                description = "Include updated reminder delivery SLA metrics and QA sign-off.",
                priority = TaskPriority.HIGH,
                category = "Work",
                dueDateMillis = todayAt(10, 0, 0),
                isCompleted = false,
                parentScheduleId = q2Id,
                parentTaskTitle = "Q2 Launch Readiness Review",
                activityNotes = "Waiting on final chart export from Maya."
            )
        )
        dao.insertTask(
            TaskEntity(
                title = "Send Harborline revised timeline PDF",
                description = "Follow-up item from yesterday's discovery workshop.",
                priority = TaskPriority.HIGH,
                category = "Follow-up",
                dueDateMillis = todayAt(14, 0, 0),
                isCompleted = false,
                parentScheduleId = doneMeetingId,
                parentTaskTitle = "Client Discovery Workshop",
                isFollowUp = true,
                activityNotes = "Highlight phase 1 manual confirmation flow."
            )
        )
        dao.insertTask(
            TaskEntity(
                title = "Confirm Rina's messaging consent",
                description = "Obtain opt-in confirmation before sending WhatsApp reminders.",
                priority = TaskPriority.MEDIUM,
                category = "Compliance",
                dueDateMillis = todayAt(13, 0, 0),
                isCompleted = false,
                parentScheduleId = vendorId,
                parentTaskTitle = "Signage Delivery Confirmation",
                isFollowUp = true
            )
        )
        dao.insertTask(
            TaskEntity(
                title = "Prepare workshop recap notes",
                description = "Share summary with internal stakeholders.",
                priority = TaskPriority.MEDIUM,
                category = "Work",
                dueDateMillis = todayAt(17, 0, -1),
                isCompleted = true,
                completedAt = todayAt(16, 20, -1),
                parentScheduleId = doneMeetingId,
                parentTaskTitle = "Client Discovery Workshop",
                activityNotes = "Recap approved and archived."
            )
        )

        // Starter Reminder History Logs
        val mayaMsg = ReminderMessageBuilder.build(
            ReminderMessageParams(
                recipientName = "Maya Lin",
                isSelf = false,
                senderName = prefs.displayName,
                eventTitle = "Q2 Launch Readiness Review",
                startTimeMillis = q2Start,
                endTimeMillis = q2End,
                location = "Studio Room B / Meet Link",
                notes = "Review release checklist, sign off on onboarding copy.",
                customNote = "Please bring the QA sign-off summary.",
                style = MessageTemplateStyle.CONCISE
            )
        )
        val davidMsg = ReminderMessageBuilder.build(
            ReminderMessageParams(
                recipientName = "David Okafor",
                isSelf = false,
                senderName = prefs.displayName,
                eventTitle = "Q2 Launch Readiness Review",
                startTimeMillis = q2Start,
                endTimeMillis = q2End,
                location = "Studio Room B / Meet Link",
                notes = "Review release checklist, sign off on onboarding copy.",
                customNote = "We will share the pilot rollout slides first.",
                style = MessageTemplateStyle.CONCISE
            )
        )
        val selfMsg = ReminderMessageBuilder.build(
            ReminderMessageParams(
                recipientName = prefs.displayName,
                isSelf = true,
                senderName = prefs.displayName,
                eventTitle = "Q2 Launch Readiness Review",
                startTimeMillis = q2Start,
                endTimeMillis = q2End,
                location = "Studio Room B / Meet Link",
                notes = "Review release checklist and rollout timeline."
            )
        )
        val workshopMsg = ReminderMessageBuilder.build(
            ReminderMessageParams(
                recipientName = "David Okafor",
                isSelf = false,
                senderName = prefs.displayName,
                eventTitle = "Client Discovery Workshop",
                startTimeMillis = sprintDoneStart,
                endTimeMillis = sprintDoneEnd,
                location = "Harborline HQ, Floor 4",
                notes = "Mapped daily dispatch workflow.",
                style = MessageTemplateStyle.FORMAL
            )
        )

        dao.insertReminderLogs(
            listOf(
                ReminderLogEntity(
                    scheduleId = q2Id,
                    contactId = null,
                    isSelf = true,
                    recipientName = prefs.displayName,
                    recipientTarget = "This device",
                    channel = ReminderChannel.PERSONAL_NOTIFICATION,
                    eventTitle = "Q2 Launch Readiness Review",
                    eventDateTimeMillis = q2Start,
                    eventLocation = "Studio Room B / Meet Link",
                    eventNotes = "Review release checklist and rollout timeline.",
                    scheduledForMillis = q2Start - 30 * 60_000L,
                    messageBody = selfMsg,
                    status = ReminderStatus.SCHEDULED,
                    consentVerified = true
                ),
                ReminderLogEntity(
                    scheduleId = q2Id,
                    contactId = contactMaya,
                    isSelf = false,
                    recipientName = "Maya Lin",
                    recipientTarget = "@mayalin_pm",
                    channel = ReminderChannel.TELEGRAM,
                    eventTitle = "Q2 Launch Readiness Review",
                    eventDateTimeMillis = q2Start,
                    eventLocation = "Studio Room B / Meet Link",
                    eventNotes = "Review release checklist.",
                    scheduledForMillis = q2Start - 30 * 60_000L,
                    messageBody = mayaMsg,
                    status = ReminderStatus.PENDING,
                    consentVerified = true
                ),
                ReminderLogEntity(
                    scheduleId = q2Id,
                    contactId = contactDavid,
                    isSelf = false,
                    recipientName = "David Okafor",
                    recipientTarget = "+447700900412",
                    channel = ReminderChannel.WHATSAPP,
                    eventTitle = "Q2 Launch Readiness Review",
                    eventDateTimeMillis = q2Start,
                    eventLocation = "Studio Room B / Meet Link",
                    eventNotes = "Pilot rollout slides first.",
                    scheduledForMillis = q2Start - 60 * 60_000L,
                    messageBody = davidMsg,
                    status = ReminderStatus.DRAFT_OPENED,
                    consentVerified = true
                ),
                ReminderLogEntity(
                    scheduleId = doneMeetingId,
                    contactId = contactDavid,
                    isSelf = false,
                    recipientName = "David Okafor",
                    recipientTarget = "+447700900412",
                    channel = ReminderChannel.WHATSAPP,
                    eventTitle = "Client Discovery Workshop",
                    eventDateTimeMillis = sprintDoneStart,
                    eventLocation = "Harborline HQ, Floor 4",
                    eventNotes = "Mapped daily dispatch workflow.",
                    scheduledForMillis = sprintDoneStart - 30 * 60_000L,
                    messageBody = workshopMsg,
                    status = ReminderStatus.SENT_MANUAL,
                    consentVerified = true,
                    sentAtMillis = sprintDoneStart - 25 * 60_000L
                )
            )
        )

        // Ensure `cal` unused warning is avoided cleanly
        @Suppress("UNUSED_VARIABLE")
        val _ignored = cal.timeInMillis
        preferences.markSeeded()
    }

    // Contacts
    suspend fun saveContact(contact: ReminderContactEntity): Long {
        val updated = if (contact.hasConsent && contact.consentUpdatedAt == null) {
            contact.copy(consentUpdatedAt = System.currentTimeMillis())
        } else {
            contact
        }
        return dao.insertContact(updated)
    }

    suspend fun deleteContact(contact: ReminderContactEntity) = dao.deleteContact(contact)

    suspend fun toggleContactConsent(contact: ReminderContactEntity, granted: Boolean, note: String = "") {
        dao.updateContact(
            contact.copy(
                hasConsent = granted,
                consentNote = note.ifBlank { if (granted) "Consent confirmed manually in DayFlow." else contact.consentNote },
                consentUpdatedAt = System.currentTimeMillis()
            )
        )
    }

    // Tasks
    suspend fun saveTask(task: TaskEntity): Long = dao.insertTask(task)

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val next = !task.isCompleted
        dao.updateTask(
            task.copy(
                isCompleted = next,
                completedAt = if (next) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun deleteTask(task: TaskEntity) = dao.deleteTask(task)

    suspend fun createFollowUpTask(
        parentScheduleId: Long?,
        parentTitle: String,
        title: String,
        description: String,
        priority: TaskPriority,
        dueDateMillis: Long
    ): Long {
        return dao.insertTask(
            TaskEntity(
                title = title.trim(),
                description = description.trim(),
                priority = priority,
                category = "Follow-up",
                dueDateMillis = dueDateMillis,
                parentScheduleId = parentScheduleId,
                parentTaskTitle = parentTitle,
                isFollowUp = true
            )
        )
    }

    // Schedules & Multi-recipient reminders
    suspend fun saveScheduleWithRecipients(
        schedule: ScheduleEntity,
        recipients: List<ScheduleRecipientEntity>,
        createReminderLogs: Boolean
    ): Long {
        val profile = userProfile.first()
        val scheduleId = dao.saveScheduleAndRecipients(schedule, recipients)
        if (createReminderLogs && recipients.isNotEmpty()) {
            val savedContacts = dao.getContactsOnce().associateBy { it.id }
            recipients.forEach { recipient ->
                val contact = recipient.contactId?.let { savedContacts[it] }
                val message = ReminderMessageBuilder.build(
                    ReminderMessageParams(
                        recipientName = recipient.recipientNameSnapshot,
                        isSelf = recipient.isSelf,
                        senderName = profile.displayName,
                        eventTitle = schedule.title,
                        startTimeMillis = schedule.startTimeMillis,
                        endTimeMillis = schedule.endTimeMillis,
                        location = schedule.location,
                        notes = schedule.activityNotes,
                        customNote = recipient.customNote,
                        style = schedule.templateStyle
                    )
                )
                val triggerAt = schedule.startTimeMillis - (recipient.leadTimeMinutes * 60_000L)
                val isLocal = recipient.channel == ReminderChannel.PERSONAL_NOTIFICATION
                val initialStatus = if (isLocal) ReminderStatus.SCHEDULED else ReminderStatus.PENDING
                val logId = dao.insertReminderLog(
                    ReminderLogEntity(
                        scheduleId = scheduleId,
                        contactId = recipient.contactId,
                        isSelf = recipient.isSelf,
                        recipientName = recipient.recipientNameSnapshot,
                        recipientTarget = recipient.recipientTargetSnapshot,
                        channel = recipient.channel,
                        eventTitle = schedule.title,
                        eventDateTimeMillis = schedule.startTimeMillis,
                        eventLocation = schedule.location,
                        eventNotes = schedule.activityNotes,
                        scheduledForMillis = triggerAt,
                        messageBody = message,
                        status = initialStatus,
                        consentVerified = recipient.isSelf || (contact?.hasConsent == true)
                    )
                )
                if (isLocal && profile.notificationsEnabled) {
                    val result = LocalNotificationHelper.scheduleLocalReminder(
                        context = context,
                        logId = logId,
                        triggerAtMillis = triggerAt,
                        title = "DayFlow: ${schedule.title}",
                        message = message
                    )
                    if (result is DispatchResult.NotifiedImmediately) {
                        dao.updateReminderStatus(logId, ReminderStatus.DELIVERED_LOCAL, System.currentTimeMillis())
                    } else if (result is DispatchResult.Failed) {
                        dao.markReminderError(logId, ReminderStatus.FAILED, result.reason)
                    }
                }
            }
        }
        return scheduleId
    }

    suspend fun completeScheduleWithReport(schedule: ScheduleEntity, report: String) {
        dao.updateSchedule(
            schedule.copy(
                isCompleted = true,
                completedAt = System.currentTimeMillis(),
                completionReport = report.trim()
            )
        )
    }

    suspend fun reopenSchedule(schedule: ScheduleEntity) {
        dao.updateSchedule(
            schedule.copy(
                isCompleted = false,
                completedAt = null
            )
        )
    }

    suspend fun deleteSchedule(schedule: ScheduleEntity) = dao.deleteSchedule(schedule)

    // Reminder Dispatch & History
    suspend fun logAndDispatchPersonalNotification(
        title: String,
        message: String,
        scheduleId: Long? = null,
        taskId: Long? = null,
        scheduledForMillis: Long = System.currentTimeMillis(),
        sendNow: Boolean = false
    ): DispatchResult {
        val profile = userProfile.first()
        val logId = dao.insertReminderLog(
            ReminderLogEntity(
                scheduleId = scheduleId,
                taskId = taskId,
                contactId = null,
                isSelf = true,
                recipientName = profile.displayName,
                recipientTarget = "This device",
                channel = ReminderChannel.PERSONAL_NOTIFICATION,
                eventTitle = title,
                eventDateTimeMillis = scheduledForMillis,
                scheduledForMillis = scheduledForMillis,
                messageBody = message,
                status = ReminderStatus.SCHEDULED,
                consentVerified = true
            )
        )
        val result = if (sendNow) {
            LocalNotificationHelper.showNotificationNow(context, logId.toInt(), "DayFlow: $title", message)
        } else {
            LocalNotificationHelper.scheduleLocalReminder(context, logId, scheduledForMillis, "DayFlow: $title", message)
        }
        when (result) {
            is DispatchResult.NotifiedImmediately -> dao.updateReminderStatus(logId, ReminderStatus.DELIVERED_LOCAL, System.currentTimeMillis())
            is DispatchResult.Failed -> dao.markReminderError(logId, ReminderStatus.FAILED, result.reason)
            else -> Unit
        }
        return result
    }

    suspend fun dispatchExistingLog(
        log: ReminderLogEntity,
        overrideMessage: String? = null,
        consentConfirmedNow: Boolean = false
    ): DispatchResult {
        val finalMessage = overrideMessage?.trim()?.takeIf { it.isNotEmpty() } ?: log.messageBody
        val updatedLog = log.copy(
            messageBody = finalMessage,
            consentVerified = log.consentVerified || consentConfirmedNow
        )
        dao.updateReminderLog(updatedLog)

        val result = when (updatedLog.channel) {
            ReminderChannel.PERSONAL_NOTIFICATION -> {
                LocalNotificationHelper.showNotificationNow(
                    context = context,
                    notificationId = updatedLog.id.toInt().coerceAtLeast(1),
                    title = "DayFlow: ${updatedLog.eventTitle}",
                    message = finalMessage
                )
            }
            ReminderChannel.WHATSAPP -> {
                MessagingIntents.openWhatsApp(context, updatedLog.recipientTarget, finalMessage)
            }
            ReminderChannel.TELEGRAM -> {
                MessagingIntents.openTelegram(context, updatedLog.recipientTarget, finalMessage)
            }
        }

        when (result) {
            is DispatchResult.OpenedExternalApp,
            is DispatchResult.CopiedFallback -> {
                dao.updateReminderStatus(updatedLog.id, ReminderStatus.DRAFT_OPENED, null)
            }
            is DispatchResult.NotifiedImmediately -> {
                dao.updateReminderStatus(updatedLog.id, ReminderStatus.DELIVERED_LOCAL, System.currentTimeMillis())
            }
            is DispatchResult.ScheduledLocal -> {
                dao.updateReminderStatus(updatedLog.id, ReminderStatus.SCHEDULED, null)
            }
            is DispatchResult.Failed -> {
                dao.markReminderError(updatedLog.id, ReminderStatus.FAILED, result.reason)
            }
            is DispatchResult.NotConfigured -> {
                dao.markReminderError(updatedLog.id, ReminderStatus.PENDING, result.message)
            }
            is DispatchResult.SentViaCloudProxy -> {
                dao.updateReminderStatus(updatedLog.id, ReminderStatus.SENT_MANUAL, System.currentTimeMillis())
            }
        }
        return result
    }

    suspend fun createAndDispatchReminder(
        schedule: ScheduleEntity,
        contact: ReminderContactEntity?,
        isSelf: Boolean,
        channel: ReminderChannel,
        messageBody: String,
        consentVerified: Boolean
    ): DispatchResult {
        val profile = userProfile.first()
        val target = when {
            isSelf || channel == ReminderChannel.PERSONAL_NOTIFICATION -> "This device"
            channel == ReminderChannel.WHATSAPP -> contact?.whatsappNumber.orEmpty()
            else -> contact?.normalizedTelegramHandle?.takeIf { it.isNotEmpty() }?.let { "@$it" }
                ?: contact?.telegramChatId.orEmpty()
        }
        val logId = dao.insertReminderLog(
            ReminderLogEntity(
                scheduleId = schedule.id.takeIf { it > 0 },
                contactId = contact?.id,
                isSelf = isSelf,
                recipientName = if (isSelf) profile.displayName else contact?.name.orEmpty(),
                recipientTarget = target,
                channel = channel,
                eventTitle = schedule.title,
                eventDateTimeMillis = schedule.startTimeMillis,
                eventLocation = schedule.location,
                eventNotes = schedule.activityNotes,
                scheduledForMillis = System.currentTimeMillis(),
                messageBody = messageBody,
                status = ReminderStatus.PENDING,
                consentVerified = isSelf || consentVerified
            )
        )
        val created = dao.getReminderLogById(logId) ?: return DispatchResult.Failed("Failed to save reminder history.")
        return dispatchExistingLog(created, messageBody, consentConfirmedNow = consentVerified)
    }

    suspend fun markReminderSentManually(log: ReminderLogEntity) {
        dao.updateReminderStatus(log.id, ReminderStatus.SENT_MANUAL, System.currentTimeMillis())
    }

    suspend fun cancelReminder(log: ReminderLogEntity) {
        if (log.channel == ReminderChannel.PERSONAL_NOTIFICATION) {
            LocalNotificationHelper.cancelScheduledReminder(context, log.id)
        }
        dao.updateReminderStatus(log.id, ReminderStatus.CANCELLED, null)
    }

    suspend fun deleteReminderLog(log: ReminderLogEntity) {
        if (log.channel == ReminderChannel.PERSONAL_NOTIFICATION) {
            LocalNotificationHelper.cancelScheduledReminder(context, log.id)
        }
        dao.deleteReminderLog(log)
    }
}
