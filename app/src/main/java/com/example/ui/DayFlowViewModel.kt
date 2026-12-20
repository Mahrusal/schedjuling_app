package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DayFlowApp
import com.example.data.local.ContactCategory
import com.example.data.local.MessageTemplateStyle
import com.example.data.local.ReminderChannel
import com.example.data.local.ReminderContactEntity
import com.example.data.local.ReminderLogEntity
import com.example.data.local.ReminderStatus
import com.example.data.local.ScheduleEntity
import com.example.data.local.ScheduleRecipientEntity
import com.example.data.local.ScheduleWithRecipients
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.UserProfile
import com.example.data.repository.DayFlowRepository
import com.example.messaging.DispatchResult
import com.example.messaging.GatewayAvailability
import com.example.messaging.MessagingIntents
import com.example.messaging.ReminderMessageBuilder
import com.example.messaging.ReminderMessageParams
import com.example.messaging.ReminderPolicyGuard
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DayFlowTab(val route: String, val label: String) {
    TODAY("today", "Today"),
    SCHEDULE("schedule", "Schedule"),
    CONTACTS("contacts", "Contacts"),
    HISTORY("history", "History")
}

sealed class SecondaryScreen {
    data object None : SecondaryScreen()
    data class ScheduleDetail(val scheduleId: Long) : SecondaryScreen()
    data class ScheduleEditor(val scheduleId: Long? = null) : SecondaryScreen()
    data object CompletionReports : SecondaryScreen()
    data object MessagingSettings : SecondaryScreen()
}

data class DispatchSheetPayload(
    val log: ReminderLogEntity? = null,
    val schedule: ScheduleEntity? = null,
    val contact: ReminderContactEntity? = null,
    val isSelf: Boolean = false,
    val channel: ReminderChannel,
    val recipientName: String,
    val recipientTarget: String,
    val eventTitle: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long? = null,
    val location: String = "",
    val notes: String = "",
    val customNote: String = "",
    val initialMessage: String,
    val hasConsent: Boolean,
    val templateStyle: MessageTemplateStyle = MessageTemplateStyle.CONCISE
)

data class DayFlowUiState(
    val userProfile: UserProfile = UserProfile(),
    val contacts: List<ReminderContactEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val schedules: List<ScheduleWithRecipients> = emptyList(),
    val reminderLogs: List<ReminderLogEntity> = emptyList(),
    val isReady: Boolean = false
) {
    val completedTasksCount: Int get() = tasks.count { it.isCompleted }
    val pendingTasksCount: Int get() = tasks.count { !it.isCompleted }
    val followUpTasksCount: Int get() = tasks.count { it.isFollowUp }
    val completedSchedulesCount: Int get() = schedules.count { it.schedule.isCompleted }
    val pendingRemindersCount: Int
        get() = reminderLogs.count {
            it.status == ReminderStatus.PENDING ||
                it.status == ReminderStatus.DRAFT_OPENED ||
                it.status == ReminderStatus.FAILED
        }
    val sentRemindersCount: Int
        get() = reminderLogs.count {
            it.status == ReminderStatus.SENT_MANUAL ||
                it.status == ReminderStatus.DELIVERED_LOCAL
        }
    val taskCompletionRate: Float
        get() = if (tasks.isEmpty()) 0f else completedTasksCount.toFloat() / tasks.size.toFloat()
}

class DayFlowViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DayFlowApp
    val repository: DayFlowRepository = app.repository

    private val _selectedTab = MutableStateFlow(DayFlowTab.TODAY)
    val selectedTab: StateFlow<DayFlowTab> = _selectedTab.asStateFlow()

    private val _secondaryScreen = MutableStateFlow<SecondaryScreen>(SecondaryScreen.None)
    val secondaryScreen: StateFlow<SecondaryScreen> = _secondaryScreen.asStateFlow()

    private val _dispatchSheet = MutableStateFlow<DispatchSheetPayload?>(null)
    val dispatchSheet: StateFlow<DispatchSheetPayload?> = _dispatchSheet.asStateFlow()

    private val _showQuickTaskDialog = MutableStateFlow(false)
    val showQuickTaskDialog: StateFlow<Boolean> = _showQuickTaskDialog.asStateFlow()

    private val _editingTask = MutableStateFlow<TaskEntity?>(null)
    val editingTask: StateFlow<TaskEntity?> = _editingTask.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val uiState: StateFlow<DayFlowUiState> = combine(
        repository.userProfile,
        repository.contacts,
        repository.tasks,
        repository.schedulesWithRecipients,
        repository.reminderLogs
    ) { profile, contacts, tasks, schedules, logs ->
        DayFlowUiState(
            userProfile = profile,
            contacts = contacts,
            tasks = tasks,
            schedules = schedules,
            reminderLogs = logs,
            isReady = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DayFlowUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedStarterDataIfNeeded()
        }
    }

    fun selectTab(tab: DayFlowTab) {
        _selectedTab.value = tab
        _secondaryScreen.value = SecondaryScreen.None
    }

    fun openSecondary(screen: SecondaryScreen) {
        _secondaryScreen.value = screen
    }

    fun navigateBack() {
        _secondaryScreen.value = SecondaryScreen.None
    }

    fun openNewTaskEditor(task: TaskEntity? = null) {
        _editingTask.value = task
        _showQuickTaskDialog.value = true
    }

    fun dismissTaskEditor() {
        _showQuickTaskDialog.value = false
        _editingTask.value = null
    }

    fun openDispatchSheetForLog(log: ReminderLogEntity) {
        val state = uiState.value
        val contact = log.contactId?.let { id -> state.contacts.find { it.id == id } }
        val schedule = log.scheduleId?.let { id -> state.schedules.find { it.schedule.id == id }?.schedule }
        _dispatchSheet.value = DispatchSheetPayload(
            log = log,
            schedule = schedule,
            contact = contact,
            isSelf = log.isSelf,
            channel = log.channel,
            recipientName = log.recipientName,
            recipientTarget = log.recipientTarget,
            eventTitle = log.eventTitle,
            startTimeMillis = log.eventDateTimeMillis,
            endTimeMillis = schedule?.endTimeMillis,
            location = log.eventLocation,
            notes = log.eventNotes,
            initialMessage = log.messageBody,
            hasConsent = log.isSelf || log.consentVerified || (contact?.hasConsent == true),
            templateStyle = schedule?.templateStyle ?: state.userProfile.defaultTemplateStyle
        )
    }

    fun openDispatchSheetForRecipient(
        schedule: ScheduleEntity,
        recipient: ScheduleRecipientEntity
    ) {
        val state = uiState.value
        val contact = recipient.contactId?.let { id -> state.contacts.find { it.id == id } }
        val message = ReminderMessageBuilder.build(
            ReminderMessageParams(
                recipientName = recipient.recipientNameSnapshot,
                isSelf = recipient.isSelf,
                senderName = state.userProfile.displayName,
                eventTitle = schedule.title,
                startTimeMillis = schedule.startTimeMillis,
                endTimeMillis = schedule.endTimeMillis,
                location = schedule.location,
                notes = schedule.activityNotes,
                customNote = recipient.customNote,
                style = schedule.templateStyle
            )
        )
        _dispatchSheet.value = DispatchSheetPayload(
            log = null,
            schedule = schedule,
            contact = contact,
            isSelf = recipient.isSelf,
            channel = recipient.channel,
            recipientName = recipient.recipientNameSnapshot,
            recipientTarget = recipient.recipientTargetSnapshot,
            eventTitle = schedule.title,
            startTimeMillis = schedule.startTimeMillis,
            endTimeMillis = schedule.endTimeMillis,
            location = schedule.location,
            notes = schedule.activityNotes,
            customNote = recipient.customNote,
            initialMessage = message,
            hasConsent = recipient.isSelf || (contact?.hasConsent == true),
            templateStyle = schedule.templateStyle
        )
    }

    fun dismissDispatchSheet() {
        _dispatchSheet.value = null
    }

    fun rebuildMessage(payload: DispatchSheetPayload, style: MessageTemplateStyle): String {
        return ReminderMessageBuilder.build(
            ReminderMessageParams(
                recipientName = payload.recipientName,
                isSelf = payload.isSelf,
                senderName = uiState.value.userProfile.displayName,
                eventTitle = payload.eventTitle,
                startTimeMillis = payload.startTimeMillis,
                endTimeMillis = payload.endTimeMillis,
                location = payload.location,
                notes = payload.notes,
                customNote = payload.customNote,
                style = style
            )
        )
    }

    // Contact CRUD
    fun saveContact(
        id: Long,
        name: String,
        whatsappNumber: String,
        telegramUsername: String,
        telegramChatId: String,
        category: ContactCategory,
        notes: String,
        hasConsent: Boolean,
        consentNote: String
    ) {
        viewModelScope.launch {
            if (name.isBlank()) {
                _snackbarEvents.tryEmit("Please enter a contact name.")
                return@launch
            }
            val contact = ReminderContactEntity(
                id = id,
                name = name.trim(),
                whatsappNumber = whatsappNumber.trim(),
                telegramUsername = telegramUsername.trim().removePrefix("@"),
                telegramChatId = telegramChatId.trim(),
                category = category,
                notes = notes.trim(),
                hasConsent = hasConsent,
                consentNote = consentNote.trim(),
                consentUpdatedAt = if (hasConsent) System.currentTimeMillis() else null
            )
            repository.saveContact(contact)
            _snackbarEvents.tryEmit(if (id == 0L) "Saved ${contact.name} to contacts." else "Updated ${contact.name}.")
        }
    }

    fun deleteContact(contact: ReminderContactEntity) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            _snackbarEvents.tryEmit("Removed ${contact.name}.")
        }
    }

    fun toggleContactConsent(contact: ReminderContactEntity, granted: Boolean) {
        viewModelScope.launch {
            repository.toggleContactConsent(contact, granted)
            _snackbarEvents.tryEmit(
                if (granted) "Consent recorded for ${contact.name}."
                else "Consent revoked for ${contact.name}."
            )
        }
    }

    // Task CRUD
    fun saveTask(
        existing: TaskEntity?,
        title: String,
        description: String,
        priority: TaskPriority,
        category: String,
        dueDateMillis: Long,
        activityNotes: String,
        parentScheduleId: Long? = existing?.parentScheduleId,
        parentTaskTitle: String? = existing?.parentTaskTitle,
        isFollowUp: Boolean = existing?.isFollowUp ?: false
    ) {
        viewModelScope.launch {
            if (title.isBlank()) {
                _snackbarEvents.tryEmit("Task title is required.")
                return@launch
            }
            val task = (existing ?: TaskEntity(title = "")).copy(
                title = title.trim(),
                description = description.trim(),
                priority = priority,
                category = category.trim().ifEmpty { "Work" },
                dueDateMillis = dueDateMillis,
                activityNotes = activityNotes.trim(),
                parentScheduleId = parentScheduleId,
                parentTaskTitle = parentTaskTitle,
                isFollowUp = isFollowUp
            )
            repository.saveTask(task)
            dismissTaskEditor()
            _snackbarEvents.tryEmit(if (existing == null) "Task added." else "Task updated.")
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task)
            _snackbarEvents.tryEmit(if (!task.isCompleted) "Completed: ${task.title}" else "Reopened: ${task.title}")
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            _snackbarEvents.tryEmit("Task deleted.")
        }
    }

    fun createFollowUpTask(
        parentScheduleId: Long?,
        parentTitle: String,
        title: String,
        description: String,
        priority: TaskPriority,
        dueDateMillis: Long
    ) {
        viewModelScope.launch {
            if (title.isBlank()) {
                _snackbarEvents.tryEmit("Follow-up task title cannot be empty.")
                return@launch
            }
            repository.createFollowUpTask(
                parentScheduleId = parentScheduleId,
                parentTitle = parentTitle,
                title = title,
                description = description,
                priority = priority,
                dueDateMillis = dueDateMillis
            )
            _snackbarEvents.tryEmit("Follow-up task created.")
        }
    }

    // Schedule & Multi-recipient Reminders
    fun saveScheduleWithRecipients(
        schedule: ScheduleEntity,
        recipients: List<ScheduleRecipientEntity>,
        createLogs: Boolean,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            if (schedule.title.isBlank()) {
                _snackbarEvents.tryEmit("Schedule title is required.")
                return@launch
            }
            val id = repository.saveScheduleWithRecipients(schedule, recipients, createLogs)
            val msg = if (createLogs && recipients.isNotEmpty()) {
                "Schedule saved with ${recipients.size} reminder(s)."
            } else {
                "Schedule saved."
            }
            _snackbarEvents.tryEmit(msg)
            onSaved(id)
        }
    }

    fun completeScheduleWithReport(schedule: ScheduleEntity, report: String) {
        viewModelScope.launch {
            repository.completeScheduleWithReport(schedule, report)
            _snackbarEvents.tryEmit("Marked complete with report.")
        }
    }

    fun reopenSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            repository.reopenSchedule(schedule)
            _snackbarEvents.tryEmit("Schedule reopened.")
        }
    }

    fun deleteSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            repository.deleteSchedule(schedule)
            _secondaryScreen.value = SecondaryScreen.None
            _snackbarEvents.tryEmit("Schedule deleted.")
        }
    }

    // Reminder Dispatch
    fun dispatchFromSheet(
        payload: DispatchSheetPayload,
        messageBody: String,
        consentConfirmedNow: Boolean
    ) {
        viewModelScope.launch {
            if (consentConfirmedNow && payload.contact != null && !payload.contact.hasConsent) {
                repository.toggleContactConsent(payload.contact, true)
            }
            val result = if (payload.log != null) {
                repository.dispatchExistingLog(
                    log = payload.log,
                    overrideMessage = messageBody,
                    consentConfirmedNow = consentConfirmedNow
                )
            } else if (payload.schedule != null) {
                repository.createAndDispatchReminder(
                    schedule = payload.schedule,
                    contact = payload.contact,
                    isSelf = payload.isSelf,
                    channel = payload.channel,
                    messageBody = messageBody,
                    consentVerified = payload.hasConsent || consentConfirmedNow
                )
            } else {
                repository.logAndDispatchPersonalNotification(
                    title = payload.eventTitle,
                    message = messageBody,
                    sendNow = true
                )
            }
            dismissDispatchSheet()
            emitDispatchFeedback(result)
        }
    }

    fun markLogSentManually(log: ReminderLogEntity) {
        viewModelScope.launch {
            repository.markReminderSentManually(log)
            _snackbarEvents.tryEmit("Marked reminder to ${log.recipientName} as sent manually.")
        }
    }

    fun cancelReminder(log: ReminderLogEntity) {
        viewModelScope.launch {
            repository.cancelReminder(log)
            _snackbarEvents.tryEmit("Reminder cancelled.")
        }
    }

    fun deleteReminderLog(log: ReminderLogEntity) {
        viewModelScope.launch {
            repository.deleteReminderLog(log)
            _snackbarEvents.tryEmit("Reminder entry removed.")
        }
    }

    fun sendTestPersonalNotification() {
        viewModelScope.launch {
            val profile = uiState.value.userProfile
            val result = repository.logAndDispatchPersonalNotification(
                title = "Personal Reminder Test",
                message = "Hi ${profile.displayName}, DayFlow local notifications are active and ready for your schedule.",
                sendNow = true
            )
            emitDispatchFeedback(result)
        }
    }

    fun copyReminderText(message: String) {
        MessagingIntents.copyToClipboard(app, "DayFlow Reminder", message)
        _snackbarEvents.tryEmit("Reminder message copied to clipboard.")
    }

    private fun emitDispatchFeedback(result: DispatchResult) {
        val message = when (result) {
            is DispatchResult.OpenedExternalApp -> result.note ?: "Opened ${result.appName} for confirmation."
            is DispatchResult.CopiedFallback -> result.reason
            is DispatchResult.NotifiedImmediately -> "Personal notification sent."
            is DispatchResult.ScheduledLocal -> "Local reminder scheduled."
            is DispatchResult.NotConfigured -> result.message
            is DispatchResult.Failed -> result.reason
            is DispatchResult.SentViaCloudProxy -> "Sent via backend proxy."
        }
        _snackbarEvents.tryEmit(message)
    }

    // Profile & Settings
    fun updateProfile(
        displayName: String,
        email: String,
        role: String,
        defaultLeadTimeMinutes: Int,
        defaultTemplateStyle: MessageTemplateStyle
    ) {
        viewModelScope.launch {
            repository.preferences.updateProfile(
                displayName = displayName,
                email = email,
                role = role,
                defaultLeadTimeMinutes = defaultLeadTimeMinutes,
                defaultTemplateStyle = defaultTemplateStyle
            )
            _snackbarEvents.tryEmit("Profile saved.")
        }
    }

    fun updateNotificationPrefs(enabled: Boolean, requireConsent: Boolean) {
        viewModelScope.launch {
            repository.preferences.updateNotificationPreferences(enabled, requireConsent)
            _snackbarEvents.tryEmit("Reminder preferences updated.")
        }
    }

    fun updateBackendProxyUrl(url: String) {
        viewModelScope.launch {
            val trimmed = url.trim()
            if (trimmed.isNotEmpty() && !ReminderPolicyGuard.isValidHttpsProxyUrl(trimmed)) {
                _snackbarEvents.tryEmit("Use a valid https:// backend URL without embedded tokens or secrets.")
                return@launch
            }
            if (ReminderPolicyGuard.containsPotentialSecret(trimmed)) {
                _snackbarEvents.tryEmit("Never enter API keys or bot tokens in the app.")
                return@launch
            }
            repository.preferences.updateBackendProxyUrl(trimmed)
            _snackbarEvents.tryEmit(
                if (trimmed.isEmpty()) "Backend proxy cleared. Using on-device intents."
                else "HTTPS proxy endpoint saved (no secrets stored locally)."
            )
        }
    }

    fun getGatewayStatuses(): List<GatewayAvailability> {
        val url = uiState.value.userProfile.backendProxyBaseUrl
        return listOf(
            MessagingIntents.getAvailability(app, ReminderChannel.PERSONAL_NOTIFICATION),
            MessagingIntents.getAvailability(app, ReminderChannel.WHATSAPP),
            MessagingIntents.getAvailability(app, ReminderChannel.TELEGRAM),
            repository.whatsAppProxyGateway(url).checkAvailability(),
            repository.telegramProxyGateway(url).checkAvailability()
        )
    }

    fun shareCompletionReport() {
        val state = uiState.value
        val reportText = buildCompletionReportText(state)
        val ok = MessagingIntents.shareTextReport(
            context = app,
            subject = "DayFlow Completion Report",
            body = reportText
        )
        if (!ok) {
            MessagingIntents.copyToClipboard(app, "DayFlow Completion Report", reportText)
            _snackbarEvents.tryEmit("Report copied to clipboard.")
        }
    }

    fun buildCompletionReportText(state: DayFlowUiState = uiState.value): String {
        val dateStr = ReminderMessageBuilder.formatDate(System.currentTimeMillis())
        return buildString {
            appendLine("DAYFLOW COMPLETION REPORT")
            appendLine("Owner: ${state.userProfile.displayName}")
            appendLine("Generated: $dateStr")
            appendLine()
            appendLine("TASKS SUMMARY")
            appendLine("- Completed: ${state.completedTasksCount} / ${state.tasks.size} (${(state.taskCompletionRate * 100).toInt()}%)")
            appendLine("- Pending: ${state.pendingTasksCount}")
            appendLine("- Follow-up Tasks: ${state.followUpTasksCount}")
            appendLine()
            appendLine("SCHEDULES & COMPLETION REPORTS")
            state.schedules.forEach { swr ->
                val s = swr.schedule
                val status = if (s.isCompleted) "DONE" else "OPEN"
                appendLine("- [$status] ${s.title} (${ReminderMessageBuilder.formatShortDateTime(s.startTimeMillis)})")
                if (s.completionReport.isNotBlank()) {
                    appendLine("  Report: ${s.completionReport}")
                }
            }
            appendLine()
            appendLine("REMINDER DELIVERY SUMMARY")
            appendLine("- Total Logged: ${state.reminderLogs.size}")
            appendLine("- Sent / Notified: ${state.sentRemindersCount}")
            appendLine("- Pending / Drafts: ${state.pendingRemindersCount}")
        }.trim()
    }
}
