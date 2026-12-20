package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderChannel
import com.example.data.local.ReminderLogEntity
import com.example.data.local.ReminderStatus
import com.example.messaging.ReminderMessageBuilder
import com.example.ui.components.ChannelBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ReminderStatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderHistoryScreen(
    logs: List<ReminderLogEntity>,
    onReviewAndSend: (ReminderLogEntity) -> Unit,
    onMarkSentManually: (ReminderLogEntity) -> Unit,
    onDeleteLog: (ReminderLogEntity) -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }

    val filtered = remember(logs, query, filter) {
        logs.filter { log ->
            val matchQuery = query.isBlank() ||
                log.recipientName.contains(query, ignoreCase = true) ||
                log.eventTitle.contains(query, ignoreCase = true) ||
                log.recipientTarget.contains(query, ignoreCase = true)
            val matchFilter = when (filter) {
                "Pending" -> log.status == ReminderStatus.PENDING || log.status == ReminderStatus.DRAFT_OPENED || log.status == ReminderStatus.SCHEDULED
                "Sent" -> log.status == ReminderStatus.SENT_MANUAL || log.status == ReminderStatus.DELIVERED_LOCAL
                "WhatsApp" -> log.channel == ReminderChannel.WHATSAPP
                "Telegram" -> log.channel == ReminderChannel.TELEGRAM
                "Personal" -> log.channel == ReminderChannel.PERSONAL_NOTIFICATION
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    val pendingCount = logs.count {
        it.status == ReminderStatus.PENDING || it.status == ReminderStatus.DRAFT_OPENED || it.status == ReminderStatus.SCHEDULED
    }
    val sentCount = logs.count {
        it.status == ReminderStatus.SENT_MANUAL || it.status == ReminderStatus.DELIVERED_LOCAL
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Reminder History", style = MaterialTheme.typography.headlineSmall) },
                actions = {
                    IconButton(onClick = onOpenReports) {
                        Icon(Icons.Rounded.Assessment, contentDescription = "Completion Reports")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Messaging Settings")
                    }
                }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryCountChip("Total", logs.size, Modifier.weight(1f))
                    HistoryCountChip("Pending", pendingCount, Modifier.weight(1f))
                    HistoryCountChip("Sent", sentCount, Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search recipient or event...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
                    shape = MaterialTheme.shapes.medium
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Pending", "Sent", "WhatsApp", "Telegram", "Personal").forEach { label ->
                        FilterChip(
                            selected = filter == label,
                            onClick = { filter = label },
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
                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No reminder logs match",
                            subtitle = "Create a schedule with recipients to generate personalized reminders across WhatsApp, Telegram, and local alerts.",
                            showIllustration = false
                        )
                    }
                } else {
                    items(filtered, key = { "log_${it.id}" }) { log ->
                        ReminderHistoryCard(
                            log = log,
                            onReviewAndSend = { onReviewAndSend(log) },
                            onMarkSentManually = { onMarkSentManually(log) },
                            onDelete = { onDeleteLog(log) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCountChip(label: String, value: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$value", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReminderHistoryCard(
    log: ReminderLogEntity,
    onReviewAndSend: () -> Unit,
    onMarkSentManually: () -> Unit,
    onDelete: () -> Unit
) {
    val canMarkSent = log.channel != ReminderChannel.PERSONAL_NOTIFICATION &&
        log.status != ReminderStatus.SENT_MANUAL &&
        log.status != ReminderStatus.CANCELLED

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelBadge(channel = log.channel)
                ReminderStatusBadge(status = log.status)
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(log.eventTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "To: ${log.recipientName} (${log.recipientTarget})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Scheduled: ${ReminderMessageBuilder.formatShortDateTime(log.scheduledForMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (log.sentAtMillis != null) {
                    Text(
                        text = "Recorded sent: ${ReminderMessageBuilder.formatShortDateTime(log.sentAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!log.lastError.isNullOrBlank()) {
                    Text(
                        text = log.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Text(
                text = log.messageBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onReviewAndSend,
                    modifier = Modifier.weight(1f).testTag("review_log_${log.id}")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (log.isSelf) "Notify" else "Open", maxLines = 1)
                }
                if (canMarkSent) {
                    OutlinedButton(
                        onClick = onMarkSentManually,
                        modifier = Modifier.weight(1f).testTag("mark_sent_${log.id}")
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark Sent", maxLines = 1)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder log", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
