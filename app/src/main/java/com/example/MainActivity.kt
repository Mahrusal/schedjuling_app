package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.messaging.LocalNotificationHelper
import com.example.ui.DayFlowTab
import com.example.ui.DayFlowViewModel
import com.example.ui.SecondaryScreen
import com.example.ui.components.ReminderDispatchSheet
import com.example.ui.screens.CompletionReportsScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.MessagingSettingsScreen
import com.example.ui.screens.ReminderHistoryScreen
import com.example.ui.screens.ScheduleDetailScreen
import com.example.ui.screens.ScheduleEditorScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.TaskEditorDialog
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.DayFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DayFlowTheme {
                DayFlowRoot()
            }
        }
    }
}

@Composable
fun DayFlowRoot(vm: DayFlowViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val secondary by vm.secondaryScreen.collectAsStateWithLifecycle()
    val dispatchPayload by vm.dispatchSheet.collectAsStateWithLifecycle()
    val showTaskDialog by vm.showQuickTaskDialog.collectAsStateWithLifecycle()
    val editingTask by vm.editingTask.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var hasNotifPermission by remember {
        mutableStateOf(LocalNotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Request POST_NOTIFICATIONS gracefully on Android 13+ on first entry if not granted
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        when (val screen = secondary) {
            is SecondaryScreen.ScheduleEditor -> {
                val existing = screen.scheduleId?.let { id -> state.schedules.find { it.schedule.id == id } }
                Scaffold(
                    contentWindowInsets = WindowInsets(0),
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ScheduleEditorScreen(
                            existing = existing,
                            contacts = state.contacts,
                            ownerName = state.userProfile.displayName,
                            defaultLeadTimeMinutes = state.userProfile.defaultLeadTimeMinutes,
                            defaultTemplateStyle = state.userProfile.defaultTemplateStyle,
                            onSave = { sched, recs, createLogs ->
                                vm.saveScheduleWithRecipients(sched, recs, createLogs) { savedId ->
                                    vm.openSecondary(SecondaryScreen.ScheduleDetail(savedId))
                                }
                            },
                            onBack = { vm.navigateBack() },
                            onOpenContacts = { vm.selectTab(DayFlowTab.CONTACTS) }
                        )
                    }
                }
            }

            is SecondaryScreen.ScheduleDetail -> {
                val item = state.schedules.find { it.schedule.id == screen.scheduleId }
                if (item == null) {
                    LaunchedEffect(Unit) { vm.navigateBack() }
                } else {
                    val followUps = state.tasks.filter { it.parentScheduleId == item.schedule.id }
                    Scaffold(
                        contentWindowInsets = WindowInsets(0),
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { padding ->
                        Box(modifier = Modifier.padding(padding)) {
                            ScheduleDetailScreen(
                                item = item,
                                contacts = state.contacts,
                                followUpTasks = followUps,
                                onEdit = { vm.openSecondary(SecondaryScreen.ScheduleEditor(item.schedule.id)) },
                                onDelete = { vm.deleteSchedule(item.schedule) },
                                onSendRecipientReminder = { r -> vm.openDispatchSheetForRecipient(item.schedule, r) },
                                onCompleteWithReport = { report -> vm.completeScheduleWithReport(item.schedule, report) },
                                onReopen = { vm.reopenSchedule(item.schedule) },
                                onAddFollowUp = { title, desc, priority, due ->
                                    vm.createFollowUpTask(item.schedule.id, item.schedule.title, title, desc, priority, due)
                                },
                                onToggleTask = { vm.toggleTaskCompleted(it) },
                                onBack = { vm.navigateBack() }
                            )
                        }
                    }
                }
            }

            SecondaryScreen.CompletionReports -> {
                Scaffold(
                    contentWindowInsets = WindowInsets(0),
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        CompletionReportsScreen(
                            state = state,
                            onShareReport = { vm.shareCompletionReport() },
                            onOpenSchedule = { id -> vm.openSecondary(SecondaryScreen.ScheduleDetail(id)) },
                            onBack = { vm.navigateBack() }
                        )
                    }
                }
            }

            SecondaryScreen.MessagingSettings -> {
                Scaffold(
                    contentWindowInsets = WindowInsets(0),
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        MessagingSettingsScreen(
                            profile = state.userProfile,
                            gatewayStatuses = remember(state.userProfile.backendProxyBaseUrl, hasNotifPermission) {
                                vm.getGatewayStatuses()
                            },
                            hasNotificationPermission = hasNotifPermission,
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onSaveProfile = vm::updateProfile,
                            onUpdateNotificationPrefs = vm::updateNotificationPrefs,
                            onSaveProxyUrl = vm::updateBackendProxyUrl,
                            onSendTestNotification = vm::sendTestPersonalNotification,
                            onBack = { vm.navigateBack() }
                        )
                    }
                }
            }

            SecondaryScreen.None -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar {
                                DayFlowTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { vm.selectTab(tab) },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                        icon = {
                                            NavTabIcon(
                                                tab = tab,
                                                selected = selected,
                                                pendingCount = state.pendingRemindersCount
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                                DayFlowTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { vm.selectTab(tab) },
                                        icon = {
                                            NavTabIcon(
                                                tab = tab,
                                                selected = selected,
                                                pendingCount = state.pendingRemindersCount
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (selectedTab) {
                                DayFlowTab.TODAY -> TodayScreen(
                                    state = state,
                                    onNavigateTab = vm::selectTab,
                                    onOpenScheduleDetail = { id -> vm.openSecondary(SecondaryScreen.ScheduleDetail(id)) },
                                    onNewSchedule = { vm.openSecondary(SecondaryScreen.ScheduleEditor(null)) },
                                    onNewTask = { vm.openNewTaskEditor(null) },
                                    onToggleTask = vm::toggleTaskCompleted,
                                    onOpenReports = { vm.openSecondary(SecondaryScreen.CompletionReports) },
                                    onOpenSettings = { vm.openSecondary(SecondaryScreen.MessagingSettings) },
                                    onTestNotification = vm::sendTestPersonalNotification
                                )

                                DayFlowTab.SCHEDULE -> ScheduleScreen(
                                    state = state,
                                    onOpenScheduleDetail = { id -> vm.openSecondary(SecondaryScreen.ScheduleDetail(id)) },
                                    onNewSchedule = { vm.openSecondary(SecondaryScreen.ScheduleEditor(null)) },
                                    onNewTask = { vm.openNewTaskEditor(it) },
                                    onToggleTask = vm::toggleTaskCompleted,
                                    onOpenReports = { vm.openSecondary(SecondaryScreen.CompletionReports) }
                                )

                                DayFlowTab.CONTACTS -> ContactsScreen(
                                    contacts = state.contacts,
                                    onSaveContact = vm::saveContact,
                                    onDeleteContact = vm::deleteContact,
                                    onToggleConsent = vm::toggleContactConsent,
                                    onOpenSettings = { vm.openSecondary(SecondaryScreen.MessagingSettings) }
                                )

                                DayFlowTab.HISTORY -> ReminderHistoryScreen(
                                    logs = state.reminderLogs,
                                    onReviewAndSend = vm::openDispatchSheetForLog,
                                    onMarkSentManually = vm::markLogSentManually,
                                    onDeleteLog = vm::deleteReminderLog,
                                    onOpenReports = { vm.openSecondary(SecondaryScreen.CompletionReports) },
                                    onOpenSettings = { vm.openSecondary(SecondaryScreen.MessagingSettings) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Shared Modal Sheets & Dialogs
    dispatchPayload?.let { payload ->
        ReminderDispatchSheet(
            payload = payload,
            requireConsentConfirmation = state.userProfile.requireConsentConfirmation,
            onRebuildMessage = { style -> vm.rebuildMessage(payload, style) },
            onCopyMessage = vm::copyReminderText,
            onDispatch = { message, consentConfirmed -> vm.dispatchFromSheet(payload, message, consentConfirmed) },
            onMarkSentManually = payload.log?.let { log -> { vm.markLogSentManually(log) } },
            onDismiss = vm::dismissDispatchSheet
        )
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            existing = editingTask,
            onSave = { title, desc, priority, cat, due, notes ->
                vm.saveTask(editingTask, title, desc, priority, cat, due, notes)
            },
            onDelete = editingTask?.let { t ->
                {
                    vm.deleteTask(t)
                    vm.dismissTaskEditor()
                }
            },
            onDismiss = vm::dismissTaskEditor
        )
    }
}

@Composable
private fun NavTabIcon(tab: DayFlowTab, selected: Boolean, pendingCount: Int) {
    val icon = when (tab) {
        DayFlowTab.TODAY -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
        DayFlowTab.SCHEDULE -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
        DayFlowTab.CONTACTS -> if (selected) Icons.Rounded.People else Icons.Outlined.People
        DayFlowTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    }
    if (tab == DayFlowTab.HISTORY && pendingCount > 0) {
        BadgedBox(badge = { Badge { Text(pendingCount.toString()) } }) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
