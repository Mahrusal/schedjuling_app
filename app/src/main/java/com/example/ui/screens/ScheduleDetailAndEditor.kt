package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MessageTemplateStyle
import com.example.data.local.ReminderChannel
import com.example.data.local.ReminderContactEntity
import com.example.data.local.ScheduleCategory
import com.example.data.local.ScheduleEntity
import com.example.data.local.ScheduleRecipientEntity
import com.example.data.local.ScheduleWithRecipients
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.messaging.ReminderMessageBuilder
import com.example.ui.components.ChannelBadge
import com.example.ui.components.ConsentBadge
import com.example.ui.components.InitialAvatar
import com.example.ui.components.SectionHeader
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditorScreen(
    existing: ScheduleWithRecipients?,
    contacts: List<ReminderContactEntity>,
    ownerName: String,
    defaultLeadTimeMinutes: Int,
    defaultTemplateStyle: MessageTemplateStyle,
    onSave: (ScheduleEntity, List<ScheduleRecipientEntity>, Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenContacts: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val initialStart = existing?.schedule?.startTimeMillis ?: (System.currentTimeMillis() + 3_600_000L)
    val initialEnd = existing?.schedule?.endTimeMillis ?: (initialStart + 3_600_000L)

    var title by remember(existing) { mutableStateOf(existing?.schedule?.title ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.schedule?.category ?: ScheduleCategory.MEETING) }
    var startMillis by remember(existing) { mutableLongStateOf(initialStart) }
    var endMillis by remember(existing) { mutableLongStateOf(initialEnd) }
    var location by remember(existing) { mutableStateOf(existing?.schedule?.location ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.schedule?.activityNotes ?: "") }
    var templateStyle by remember(existing) { mutableStateOf(existing?.schedule?.templateStyle ?: defaultTemplateStyle) }
    var leadTimeMinutes by remember(existing) { mutableIntStateOf(existing?.schedule?.leadTimeMinutes ?: defaultLeadTimeMinutes) }
    var includeSelf by remember(existing) {
        mutableStateOf(existing?.recipients?.any { it.isSelf } ?: true)
    }
    var createReminderLogs by remember { mutableStateOf(true) }

    // Map<contactId, selected ReminderChannel>
    val selectedRecipients = remember(existing) {
        mutableStateMapOf<Long, ReminderChannel>().apply {
            existing?.recipients?.forEach { r ->
                if (!r.isSelf && r.contactId != null) {
                    put(r.contactId, r.channel)
                }
            }
        }
    }
    val customNotesMap = remember(existing) {
        mutableStateMapOf<Long, String>().apply {
            existing?.recipients?.forEach { r ->
                if (!r.isSelf && r.contactId != null && r.customNote.isNotBlank()) {
                    put(r.contactId, r.customNote)
                }
            }
        }
    }

    fun pickDate(current: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = current }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = current
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                onPicked(updated.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun pickTime(current: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = current }
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = current
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                }
                onPicked(updated.timeInMillis)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false
        ).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "New Schedule" else "Edit Schedule") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            val schedule = (existing?.schedule ?: ScheduleEntity(title = "", startTimeMillis = startMillis, endTimeMillis = endMillis)).copy(
                                title = title.trim(),
                                category = category,
                                startTimeMillis = startMillis,
                                endTimeMillis = endMillis.coerceAtLeast(startMillis + 900_000L),
                                location = location.trim(),
                                activityNotes = notes.trim(),
                                templateStyle = templateStyle,
                                leadTimeMinutes = leadTimeMinutes
                            )
                            val recipientEntities = buildList {
                                if (includeSelf) {
                                    add(
                                        ScheduleRecipientEntity(
                                            scheduleId = schedule.id,
                                            contactId = null,
                                            isSelf = true,
                                            channel = ReminderChannel.PERSONAL_NOTIFICATION,
                                            recipientNameSnapshot = ownerName,
                                            recipientTargetSnapshot = "This device",
                                            leadTimeMinutes = leadTimeMinutes
                                        )
                                    )
                                }
                                selectedRecipients.forEach { (contactId, channel) ->
                                    val c = contacts.find { it.id == contactId } ?: return@forEach
                                    val target = when (channel) {
                                        ReminderChannel.WHATSAPP -> c.whatsappNumber
                                        ReminderChannel.TELEGRAM -> c.normalizedTelegramHandle.takeIf { it.isNotEmpty() }?.let { "@$it" } ?: c.telegramChatId
                                        ReminderChannel.PERSONAL_NOTIFICATION -> "This device"
                                    }
                                    add(
                                        ScheduleRecipientEntity(
                                            scheduleId = schedule.id,
                                            contactId = c.id,
                                            isSelf = false,
                                            channel = channel,
                                            recipientNameSnapshot = c.name,
                                            recipientTargetSnapshot = target,
                                            leadTimeMinutes = leadTimeMinutes,
                                            customNote = customNotesMap[c.id].orEmpty().trim()
                                        )
                                    )
                                }
                            }
                            onSave(schedule, recipientEntities, createReminderLogs)
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("save_schedule_button")
                    ) {
                        Text("Save")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event or meeting title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("schedule_title_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScheduleCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Date & Time", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    pickDate(startMillis) { picked ->
                                        val duration = (endMillis - startMillis).coerceAtLeast(1_800_000L)
                                        startMillis = picked
                                        endMillis = picked + duration
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(ReminderMessageBuilder.formatDate(startMillis), maxLines = 1)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { pickTime(startMillis) { startMillis = it; if (endMillis <= it) endMillis = it + 3_600_000L } },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Start: ${ReminderMessageBuilder.formatTime(startMillis)}")
                            }
                            OutlinedButton(
                                onClick = { pickTime(endMillis) { endMillis = it.coerceAtLeast(startMillis + 900_000L) } },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("End: ${ReminderMessageBuilder.formatTime(endMillis)}")
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location or meeting link") },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Activity notes & agenda") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Reminder Lead Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "At time", 15 to "15m", 30 to "30m", 60 to "1h", 1440 to "1 day").forEach { (mins, lbl) ->
                            FilterChip(
                                selected = leadTimeMinutes == mins,
                                onClick = { leadTimeMinutes = mins },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Message Tone", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MessageTemplateStyle.entries.forEach { st ->
                            FilterChip(
                                selected = templateStyle == st,
                                onClick = { templateStyle = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            }

            item { HorizontalDivider() }

            item {
                SectionHeader(
                    title = "Reminder Recipients (${selectedRecipients.size + if (includeSelf) 1 else 0})",
                    actionLabel = "Add Contact",
                    onAction = onOpenContacts
                )
            }

            // Self / Personal Local Notification row
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (includeSelf) 0.55f else 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Remind me ($ownerName)", style = MaterialTheme.typography.titleSmall)
                                Text("Android local notification on this phone", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = includeSelf,
                            onCheckedChange = { includeSelf = it },
                            modifier = Modifier.testTag("toggle_self_reminder")
                        )
                    }
                }
            }

            if (contacts.isEmpty()) {
                item {
                    Text(
                        text = "No reminder contacts yet. Add contacts with WhatsApp or Telegram details first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(contacts, key = { "pick_contact_${it.id}" }) { contact ->
                    val chosenChannel = selectedRecipients[contact.id]
                    val isSelected = chosenChannel != null
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            val defaultCh = when {
                                                contact.hasWhatsApp -> ReminderChannel.WHATSAPP
                                                contact.hasTelegram -> ReminderChannel.TELEGRAM
                                                else -> ReminderChannel.WHATSAPP
                                            }
                                            selectedRecipients[contact.id] = defaultCh
                                        } else {
                                            selectedRecipients.remove(contact.id)
                                        }
                                    },
                                    modifier = Modifier.testTag("select_recipient_${contact.id}")
                                )
                                InitialAvatar(name = contact.name, modifier = Modifier.size(38.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.name, style = MaterialTheme.typography.titleSmall)
                                    Text(contact.category.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                ConsentBadge(hasConsent = contact.hasConsent)
                            }

                            if (isSelected) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = chosenChannel == ReminderChannel.WHATSAPP,
                                        onClick = { selectedRecipients[contact.id] = ReminderChannel.WHATSAPP },
                                        enabled = contact.hasWhatsApp,
                                        label = { Text(if (contact.hasWhatsApp) "WhatsApp" else "No WhatsApp") }
                                    )
                                    FilterChip(
                                        selected = chosenChannel == ReminderChannel.TELEGRAM,
                                        onClick = { selectedRecipients[contact.id] = ReminderChannel.TELEGRAM },
                                        enabled = contact.hasTelegram,
                                        label = { Text(if (contact.hasTelegram) "Telegram" else "No Telegram") }
                                    )
                                }
                                OutlinedTextField(
                                    value = customNotesMap[contact.id].orEmpty(),
                                    onValueChange = { customNotesMap[contact.id] = it },
                                    label = { Text("Optional personal note for ${contact.name.substringBefore(" ")}") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Create reminder entries & schedule alert", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Adds each selected recipient to Reminder History for manual confirmation or local notification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = createReminderLogs, onCheckedChange = { createReminderLogs = it })
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDetailScreen(
    item: ScheduleWithRecipients,
    contacts: List<ReminderContactEntity>,
    followUpTasks: List<TaskEntity>,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSendRecipientReminder: (ScheduleRecipientEntity) -> Unit,
    onCompleteWithReport: (String) -> Unit,
    onReopen: () -> Unit,
    onAddFollowUp: (title: String, desc: String, priority: TaskPriority, dueMillis: Long) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val schedule = item.schedule
    var showCompleteDialog by remember { mutableStateOf(false) }
    var showFollowUpDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Schedule Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_schedule_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Schedule")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Schedule", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = schedule.category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (schedule.isCompleted) {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                                    Text(
                                        "Completed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(schedule.title, style = MaterialTheme.typography.headlineSmall)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(
                                ReminderMessageBuilder.formatDateTimeRange(schedule.startTimeMillis, schedule.endTimeMillis),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (schedule.location.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Text(schedule.location, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (schedule.activityNotes.isNotBlank()) {
                            HorizontalDivider()
                            Text("Activity Notes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(schedule.activityNotes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Recipients section
            item {
                SectionHeader(
                    title = "Recipients (${item.recipients.size})",
                    actionLabel = "Edit List",
                    onAction = onEdit
                )
            }

            if (item.recipients.isEmpty()) {
                item {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Assign WhatsApp, Telegram, or Personal Recipients")
                    }
                }
            } else {
                items(item.recipients, key = { "detail_rec_${it.id}" }) { r ->
                    val contact = r.contactId?.let { id -> contacts.find { it.id == id } }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                InitialAvatar(name = r.recipientNameSnapshot, modifier = Modifier.size(40.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (r.isSelf) "${r.recipientNameSnapshot} (You)" else r.recipientNameSnapshot,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = r.recipientTargetSnapshot,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                ChannelBadge(channel = r.channel, compact = true)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!r.isSelf) {
                                    ConsentBadge(hasConsent = contact?.hasConsent == true)
                                } else {
                                    Text(
                                        "Alert ${r.leadTimeMinutes}m before",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onSendRecipientReminder(r) },
                                    modifier = Modifier.testTag("send_recipient_${r.id}")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (r.isSelf) "Notify Me" else "Prepare & Send")
                                }
                            }
                        }
                    }
                }
            }

            // Completion Report Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Completion Report", style = MaterialTheme.typography.titleMedium)
                        if (schedule.completionReport.isNotBlank()) {
                            Text(schedule.completionReport, style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text(
                                "Record outcomes, decisions, and completion notes when this schedule wraps up.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showCompleteDialog = true },
                                modifier = Modifier.testTag("complete_schedule_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (schedule.isCompleted) "Update Report" else "Mark Complete")
                            }
                            if (schedule.isCompleted) {
                                OutlinedButton(onClick = onReopen) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reopen")
                                }
                            }
                        }
                    }
                }
            }

            // Follow-up Tasks
            item {
                SectionHeader(
                    title = "Follow-up Tasks (${followUpTasks.size})",
                    actionLabel = "Add Follow-up",
                    onAction = { showFollowUpDialog = true }
                )
            }

            if (followUpTasks.isEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { showFollowUpDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Follow-up Task")
                    }
                }
            } else {
                items(followUpTasks, key = { "fu_${it.id}" }) { task ->
                    TaskRowCard(
                        task = task,
                        onToggleComplete = { onToggleTask(task) },
                        onClick = { onToggleTask(task) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showCompleteDialog) {
        var reportText by remember { mutableStateOf(schedule.completionReport) }
        AlertDialog(
            onDismissRequest = { showCompleteDialog = false },
            title = { Text("Completion Report") },
            text = {
                OutlinedTextField(
                    value = reportText,
                    onValueChange = { reportText = it },
                    label = { Text("Summary, decisions, and outcomes") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("completion_report_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCompleteWithReport(reportText)
                        showCompleteDialog = false
                    },
                    modifier = Modifier.testTag("save_completion_report_button")
                ) {
                    Text("Save & Complete")
                }
            },
            dismissButton = { TextButton(onClick = { showCompleteDialog = false }) { Text("Cancel") } }
        )
    }

    if (showFollowUpDialog) {
        var fuTitle by remember { mutableStateOf("") }
        var fuDesc by remember { mutableStateOf("") }
        var fuPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
        AlertDialog(
            onDismissRequest = { showFollowUpDialog = false },
            title = { Text("New Follow-up Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fuTitle,
                        onValueChange = { fuTitle = it },
                        label = { Text("Action item") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fuDesc,
                        onValueChange = { fuDesc = it },
                        label = { Text("Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(selected = fuPriority == p, onClick = { fuPriority = p }, label = { Text(p.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddFollowUp(fuTitle, fuDesc, fuPriority, System.currentTimeMillis() + 86_400_000L)
                        showFollowUpDialog = false
                    },
                    enabled = fuTitle.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showFollowUpDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete schedule?") },
            text = { Text("This removes \"${schedule.title}\" and its recipient assignments. History logs are retained.") },
            confirmButton = {
                Button(onClick = { showDeleteConfirm = false; onDelete() }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}
