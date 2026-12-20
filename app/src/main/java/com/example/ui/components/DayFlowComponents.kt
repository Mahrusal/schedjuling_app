package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MessageTemplateStyle
import com.example.data.local.ReminderChannel
import com.example.data.local.ReminderStatus
import com.example.data.local.TaskPriority
import com.example.ui.DispatchSheetPayload
import com.example.ui.theme.ErrorContainerDark
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.PersonalTeal
import com.example.ui.theme.PersonalTealBg
import com.example.ui.theme.PersonalTealBgDark
import com.example.ui.theme.SuccessContainerLight
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TelegramBlueBg
import com.example.ui.theme.TelegramBlueBgDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenBg
import com.example.ui.theme.WhatsAppGreenBgDark

@Composable
fun channelColors(channel: ReminderChannel): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (channel) {
        ReminderChannel.WHATSAPP -> (if (dark) Color(0xFF86EFAC) else WhatsAppGreen) to
            (if (dark) WhatsAppGreenBgDark else WhatsAppGreenBg)
        ReminderChannel.TELEGRAM -> (if (dark) Color(0xFF7DD3FC) else TelegramBlue) to
            (if (dark) TelegramBlueBgDark else TelegramBlueBg)
        ReminderChannel.PERSONAL_NOTIFICATION -> (if (dark) Color(0xFF5EEAD4) else PersonalTeal) to
            (if (dark) PersonalTealBgDark else PersonalTealBg)
    }
}

fun channelIcon(channel: ReminderChannel): ImageVector = when (channel) {
    ReminderChannel.WHATSAPP -> Icons.Rounded.Forum
    ReminderChannel.TELEGRAM -> Icons.AutoMirrored.Rounded.Send
    ReminderChannel.PERSONAL_NOTIFICATION -> Icons.Rounded.NotificationsActive
}

@Composable
fun ChannelBadge(
    channel: ReminderChannel,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (fg, bg) = channelColors(channel)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = channelIcon(channel),
                contentDescription = channel.label,
                tint = fg,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
            )
            Text(
                text = if (compact) channel.shortLabel else channel.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ReminderStatusBadge(
    status: ReminderStatus,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val (fg, bg) = when (status) {
        ReminderStatus.SENT_MANUAL, ReminderStatus.DELIVERED_LOCAL ->
            (if (dark) Color(0xFF6EE7B7) else SuccessEmerald) to
                (if (dark) Color(0xFF064E3B) else SuccessContainerLight)
        ReminderStatus.DRAFT_OPENED ->
            (if (dark) Color(0xFF7DD3FC) else TelegramBlue) to
                (if (dark) TelegramBlueBgDark else TelegramBlueBg)
        ReminderStatus.SCHEDULED ->
            (if (dark) Color(0xFF5EEAD4) else PersonalTeal) to
                (if (dark) PersonalTealBgDark else PersonalTealBg)
        ReminderStatus.PENDING ->
            (if (dark) Color(0xFFFCD34D) else WarningAmber) to
                (if (dark) Color(0xFF451A03) else Color(0xFFFEF3C7))
        ReminderStatus.FAILED ->
            (if (dark) Color(0xFFFDA4AF) else ErrorCrimson) to
                (if (dark) ErrorContainerDark else ErrorContainerLight)
        ReminderStatus.CANCELLED ->
            MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun ConsentBadge(
    hasConsent: Boolean,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val fg = if (hasConsent) {
        if (dark) Color(0xFF6EE7B7) else SuccessEmerald
    } else {
        if (dark) Color(0xFFFCD34D) else WarningAmber
    }
    val bg = if (hasConsent) {
        if (dark) Color(0xFF064E3B) else SuccessContainerLight
    } else {
        if (dark) Color(0xFF451A03) else Color(0xFFFEF3C7)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (hasConsent) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber,
                contentDescription = if (hasConsent) "Consent verified" else "Consent pending",
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = if (hasConsent) "Opted in" else "Consent needed",
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PriorityBadge(priority: TaskPriority, modifier: Modifier = Modifier) {
    val (fg, bg) = when (priority) {
        TaskPriority.HIGH -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiaryContainer
        TaskPriority.LOW -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = priority.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun InitialAvatar(
    name: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier.size(44.dp)
) {
    val initials = name.trim()
        .split(Regex("\\s+"))
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "DF" }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showIllustration: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showIllustration) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_contacts),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDispatchSheet(
    payload: DispatchSheetPayload,
    requireConsentConfirmation: Boolean,
    onRebuildMessage: (MessageTemplateStyle) -> String,
    onCopyMessage: (String) -> Unit,
    onDispatch: (message: String, consentConfirmedNow: Boolean) -> Unit,
    onMarkSentManually: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var message by remember(payload) { mutableStateOf(payload.initialMessage) }
    var selectedStyle by remember(payload) { mutableStateOf(payload.templateStyle) }
    var consentChecked by remember(payload) { mutableStateOf(payload.hasConsent) }

    val needsConsentGate = !payload.isSelf &&
        payload.channel != ReminderChannel.PERSONAL_NOTIFICATION &&
        requireConsentConfirmation &&
        !payload.hasConsent

    val isChatIdOnlyTelegram = payload.channel == ReminderChannel.TELEGRAM &&
        (payload.recipientTarget.startsWith("ID:") || payload.recipientTarget.matches(Regex("^-?\\d+$")))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (payload.isSelf) "Send Personal Alert" else "Review & Send Reminder",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = payload.eventTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ChannelBadge(channel = payload.channel)
            }

            // Recipient Summary Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InitialAvatar(name = payload.recipientName)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = payload.recipientName,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = payload.recipientTarget.ifBlank { "No target set" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!payload.isSelf) {
                        ConsentBadge(hasConsent = consentChecked)
                    }
                }
            }

            if (isChatIdOnlyTelegram) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "This contact uses a numeric Telegram Chat ID. Direct chat ID delivery requires a future Bot API backend proxy, so DayFlow will copy the message and open Telegram share for manual selection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Template Selector (for external messages)
            if (!payload.isSelf) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Message Tone",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MessageTemplateStyle.entries.forEach { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = {
                                    selectedStyle = style
                                    message = onRebuildMessage(style)
                                },
                                label = { Text(style.label) }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Prepared reminder message") },
                minLines = 5,
                maxLines = 9,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dispatch_message_input"),
                shape = MaterialTheme.shapes.medium
            )

            // Consent & policy notice
            Surface(
                color = if (needsConsentGate && !consentChecked) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (needsConsentGate && !consentChecked) Icons.Rounded.WarningAmber else Icons.Rounded.Policy,
                            contentDescription = null,
                            tint = if (needsConsentGate && !consentChecked) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (needsConsentGate && !consentChecked) {
                                stringResource(R.string.policy_consent_warning)
                            } else {
                                stringResource(R.string.policy_manual_notice)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (needsConsentGate && !consentChecked) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }

                    if (needsConsentGate) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = consentChecked,
                                onCheckedChange = { consentChecked = it },
                                modifier = Modifier.testTag("consent_confirm_checkbox")
                            )
                            Text(
                                text = "I confirm ${payload.recipientName} consented to receive this reminder.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Primary Dispatch Action
            Button(
                onClick = { onDispatch(message, consentChecked && !payload.hasConsent) },
                enabled = message.isNotBlank() && (!needsConsentGate || consentChecked),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("dispatch_confirm_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (payload.channel) {
                        ReminderChannel.WHATSAPP -> WhatsAppGreen
                        ReminderChannel.TELEGRAM -> TelegramBlue
                        ReminderChannel.PERSONAL_NOTIFICATION -> MaterialTheme.colorScheme.primary
                    }
                )
            ) {
                Icon(
                    imageVector = channelIcon(payload.channel),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (payload.channel) {
                        ReminderChannel.WHATSAPP -> "Open in WhatsApp"
                        ReminderChannel.TELEGRAM -> "Open in Telegram"
                        ReminderChannel.PERSONAL_NOTIFICATION -> "Send Notification Now"
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopyMessage(message) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Text")
                }

                if (onMarkSentManually != null && !payload.isSelf) {
                    OutlinedButton(
                        onClick = {
                            onMarkSentManually()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_mark_sent_button")
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark Sent")
                    }
                }
            }
        }
    }
}
