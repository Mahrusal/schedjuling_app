package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ContactCategory
import com.example.data.local.ReminderContactEntity
import com.example.ui.components.ConsentBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InitialAvatar
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    contacts: List<ReminderContactEntity>,
    onSaveContact: (
        id: Long,
        name: String,
        whatsappNumber: String,
        telegramUsername: String,
        telegramChatId: String,
        category: ContactCategory,
        notes: String,
        hasConsent: Boolean,
        consentNote: String
    ) -> Unit,
    onDeleteContact: (ReminderContactEntity) -> Unit,
    onToggleConsent: (ReminderContactEntity, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ContactCategory?>(null) }
    var editingContact by remember { mutableStateOf<ReminderContactEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = remember(contacts, query, selectedCategory) {
        contacts.filter { c ->
            val matchCat = selectedCategory == null || c.category == selectedCategory
            val matchQuery = query.isBlank() ||
                c.name.contains(query, ignoreCase = true) ||
                c.whatsappNumber.contains(query, ignoreCase = true) ||
                c.telegramUsername.contains(query, ignoreCase = true) ||
                c.telegramChatId.contains(query, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Reminder Contacts", style = MaterialTheme.typography.headlineSmall) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Policy, contentDescription = "Consent & Messaging Policies")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingContact = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Contact") },
                modifier = Modifier.testTag("add_contact_fab")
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
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name, phone, or @username...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contacts_search_input"),
                    shape = MaterialTheme.shapes.medium
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${contacts.size})") }
                    )
                    ContactCategory.entries.forEach { cat ->
                        val count = contacts.count { it.category == cat }
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text("${cat.label} ($count)") }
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
                            title = "No reminder contacts yet",
                            subtitle = "Save names, WhatsApp phone numbers, Telegram usernames or chat IDs, categories, and consent status.",
                            actionLabel = "Add Contact",
                            onAction = {
                                editingContact = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(filtered, key = { "contact_${it.id}" }) { contact ->
                        ContactCard(
                            contact = contact,
                            onEdit = {
                                editingContact = contact
                                showEditor = true
                            },
                            onToggleConsent = { onToggleConsent(contact, !contact.hasConsent) }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        ContactEditorDialog(
            existing = editingContact,
            onSave = { name, wa, tgUser, tgId, cat, notes, consent, consentNote ->
                onSaveContact(
                    editingContact?.id ?: 0L,
                    name, wa, tgUser, tgId, cat, notes, consent, consentNote
                )
                showEditor = false
            },
            onDelete = editingContact?.let { c ->
                {
                    onDeleteContact(c)
                    showEditor = false
                }
            },
            onDismiss = { showEditor = false }
        )
    }
}

@Composable
private fun ContactCard(
    contact: ReminderContactEntity,
    onEdit: () -> Unit,
    onToggleConsent: () -> Unit
) {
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InitialAvatar(name = contact.name)
                Column(modifier = Modifier.weight(1f)) {
                    Text(contact.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        contact.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_contact_${contact.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${contact.name}")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (contact.whatsappNumber.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = "WhatsApp", tint = WhatsAppGreen, modifier = Modifier.size(16.dp))
                        Text(contact.whatsappNumber, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (contact.hasTelegram) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Telegram", tint = TelegramBlue, modifier = Modifier.size(16.dp))
                        val details = buildList {
                            if (contact.normalizedTelegramHandle.isNotEmpty()) add("@${contact.normalizedTelegramHandle}")
                            if (contact.telegramChatId.isNotBlank()) add("Chat ID: ${contact.telegramChatId}")
                        }.joinToString(" • ")
                        Text(details, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (contact.notes.isNotBlank()) {
                    Text(
                        contact.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsentBadge(hasConsent = contact.hasConsent)
                OutlinedButton(
                    onClick = onToggleConsent,
                    modifier = Modifier.testTag("toggle_consent_${contact.id}")
                ) {
                    Text(if (contact.hasConsent) "Revoke Opt-in" else "Confirm Opt-in")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactEditorDialog(
    existing: ReminderContactEntity?,
    onSave: (
        name: String,
        whatsappNumber: String,
        telegramUsername: String,
        telegramChatId: String,
        category: ContactCategory,
        notes: String,
        hasConsent: Boolean,
        consentNote: String
    ) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var whatsapp by remember(existing) { mutableStateOf(existing?.whatsappNumber ?: "") }
    var tgUsername by remember(existing) { mutableStateOf(existing?.telegramUsername ?: "") }
    var tgChatId by remember(existing) { mutableStateOf(existing?.telegramChatId ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: ContactCategory.TEAM) }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var hasConsent by remember(existing) { mutableStateOf(existing?.hasConsent ?: false) }
    var consentNote by remember(existing) { mutableStateOf(existing?.consentNote ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (existing == null) "Add Contact" else "Edit Contact")
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete contact", tint = MaterialTheme.colorScheme.error)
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
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Contact name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_name_input")
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("WhatsApp number (+country code)") },
                    placeholder = { Text("+15551234567") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_whatsapp_input")
                )
                OutlinedTextField(
                    value = tgUsername,
                    onValueChange = { tgUsername = it },
                    label = { Text("Telegram username") },
                    placeholder = { Text("mayalin_pm") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_telegram_input")
                )
                OutlinedTextField(
                    value = tgChatId,
                    onValueChange = { tgChatId = it },
                    label = { Text("Telegram chat ID (optional, Bot API)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ContactCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / preferences") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Recipient consent recorded", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Required for policy-compliant reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hasConsent,
                        onCheckedChange = { hasConsent = it },
                        modifier = Modifier.testTag("contact_consent_switch")
                    )
                }
                if (hasConsent) {
                    OutlinedTextField(
                        value = consentNote,
                        onValueChange = { consentNote = it },
                        label = { Text("Consent note (e.g. Confirmed in meeting)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, whatsapp, tgUsername, tgChatId, category, notes, hasConsent, consentNote) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_contact_button")
            ) {
                Text("Save Contact")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
