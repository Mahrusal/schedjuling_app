package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.ui.DayFlowUiState
import com.example.ui.components.EmptyStatePanel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    state: DayFlowUiState,
    onOpenScheduleDetail: (Long) -> Unit,
    onNewSchedule: () -> Unit,
    onNewTask: (TaskEntity?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    var segment by remember { mutableIntStateOf(0) } // 0 = Meetings, 1 = Tasks
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") }

    val filteredSchedules = remember(state.schedules, query, filterMode) {
        state.schedules.filter { swr ->
            val matchQuery = query.isBlank() ||
                swr.schedule.title.contains(query, ignoreCase = true) ||
                swr.schedule.location.contains(query, ignoreCase = true) ||
                swr.recipients.any { it.recipientNameSnapshot.contains(query, ignoreCase = true) }
            val matchFilter = when (filterMode) {
                "Open" -> !swr.schedule.isCompleted
                "Done" -> swr.schedule.isCompleted
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    val filteredTasks = remember(state.tasks, query, filterMode) {
        state.tasks.filter { t ->
            val matchQuery = query.isBlank() ||
                t.title.contains(query, ignoreCase = true) ||
                t.description.contains(query, ignoreCase = true)
            val matchFilter = when (filterMode) {
                "Open" -> !t.isCompleted
                "Done" -> t.isCompleted
                "Follow-up" -> t.isFollowUp
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Schedule & Tasks", style = MaterialTheme.typography.headlineSmall) },
                actions = {
                    IconButton(
                        onClick = onOpenReports,
                        modifier = Modifier.testTag("schedule_reports_button")
                    ) {
                        Icon(Icons.Rounded.Assessment, contentDescription = "Completion Reports")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (segment == 0) onNewSchedule() else onNewTask(null) },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(if (segment == 0) "New Schedule" else "New Task") },
                modifier = Modifier.testTag("schedule_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = segment == 0,
                        onClick = {
                            segment = 0
                            if (filterMode == "Follow-up") filterMode = "All"
                        },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("segment_meetings")
                    ) {
                        Text("Schedules (${state.schedules.size})")
                    }
                    SegmentedButton(
                        selected = segment == 1,
                        onClick = { segment = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("segment_tasks")
                    ) {
                        Text("Tasks (${state.tasks.size})")
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(if (segment == 0) "Search title, location, or recipient..." else "Search tasks...")
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("schedule_search_input"),
                    shape = MaterialTheme.shapes.medium
                )

                val filters = if (segment == 0) listOf("All", "Open", "Done") else listOf("All", "Open", "Done", "Follow-up")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    filters.forEach { label ->
                        FilterChip(
                            selected = filterMode == label,
                            onClick = { filterMode = label },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (segment == 0) {
                    if (filteredSchedules.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = "No matching schedules",
                                subtitle = "Create a meeting or event and attach multiple WhatsApp, Telegram, or personal reminder recipients.",
                                actionLabel = "Create Schedule",
                                onAction = onNewSchedule
                            )
                        }
                    } else {
                        items(filteredSchedules, key = { "sched_${it.schedule.id}" }) { swr ->
                            ScheduleSummaryCard(
                                item = swr,
                                onClick = { onOpenScheduleDetail(swr.schedule.id) }
                            )
                        }
                    }
                } else {
                    if (filteredTasks.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = "No tasks found",
                                subtitle = "Keep track of action items, activity notes, and meeting follow-ups.",
                                actionLabel = "Add Task",
                                onAction = { onNewTask(null) },
                                showIllustration = false
                            )
                        }
                    } else {
                        items(filteredTasks, key = { "task_${it.id}" }) { task ->
                            TaskRowCard(
                                task = task,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onNewTask(task) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskEditorDialog(
    existing: TaskEntity?,
    onSave: (
        title: String,
        description: String,
        priority: TaskPriority,
        category: String,
        dueDateMillis: Long,
        activityNotes: String
    ) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: TaskPriority.MEDIUM) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Work") }
    var notes by remember(existing) { mutableStateOf(existing?.activityNotes ?: "") }
    var dueOffsetDays by remember(existing) { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(if (existing == null) "New Task" else "Edit Task")
                if (existing != null && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }
                if (existing == null) {
                    Text("Due", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Today", 1 to "Tomorrow", 3 to "3 Days").forEach { (days, lbl) ->
                            FilterChip(
                                selected = dueOffsetDays == days,
                                onClick = { dueOffsetDays = days },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Activity notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val due = existing?.dueDateMillis ?: (System.currentTimeMillis() + dueOffsetDays * 86_400_000L)
                    onSave(title, description, priority, category, due, notes)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_task_button")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.width(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
