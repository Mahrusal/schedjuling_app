package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MessageTemplateStyle
import com.example.data.local.UserProfile
import com.example.messaging.GatewayAvailability
import com.example.ui.components.ChannelBadge

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MessagingSettingsScreen(
    profile: UserProfile,
    gatewayStatuses: List<GatewayAvailability>,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSaveProfile: (name: String, email: String, role: String, leadMins: Int, style: MessageTemplateStyle) -> Unit,
    onUpdateNotificationPrefs: (enabled: Boolean, requireConsent: Boolean) -> Unit,
    onSaveProxyUrl: (String) -> Unit,
    onSendTestNotification: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var name by remember(profile) { mutableStateOf(profile.displayName) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var role by remember(profile) { mutableStateOf(profile.role) }
    var leadTime by remember(profile) { mutableIntStateOf(profile.defaultLeadTimeMinutes) }
    var style by remember(profile) { mutableStateOf(profile.defaultTemplateStyle) }
    var proxyUrl by remember(profile) { mutableStateOf(profile.backendProxyBaseUrl) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile & Messaging") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            // Logged-in user profile card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Logged-in User Profile", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Used as sender signature on personalized messages and recipient for personal notifications.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Display name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = role,
                            onValueChange = { role = it },
                            label = { Text("Role / title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Default reminder lead time", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15 to "15m", 30 to "30m", 60 to "1h", 1440 to "1 day").forEach { (mins, lbl) ->
                                FilterChip(selected = leadTime == mins, onClick = { leadTime = mins }, label = { Text(lbl) })
                            }
                        }
                        Text("Default message tone", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MessageTemplateStyle.entries.forEach { s ->
                                FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s.label) })
                            }
                        }
                        Button(
                            onClick = { onSaveProfile(name, email, role, leadTime, style) },
                            modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                        ) {
                            Text("Save Profile")
                        }
                    }
                }
            }

            // Notifications & Consent Policy
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Personal Alerts & Consent", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Local notifications", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (hasNotificationPermission) "Permission granted" else "Permission required on Android 13+",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasNotificationPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            Switch(
                                checked = profile.notificationsEnabled,
                                onCheckedChange = { onUpdateNotificationPrefs(it, profile.requireConsentConfirmation) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (!hasNotificationPermission) {
                                Button(onClick = onRequestNotificationPermission, modifier = Modifier.weight(1f)) {
                                    Text("Allow Alerts")
                                }
                            }
                            OutlinedButton(
                                onClick = onSendTestNotification,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Alert")
                            }
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Require consent confirmation", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Block WhatsApp/Telegram intents until contact opt-in is verified.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = profile.requireConsentConfirmation,
                                onCheckedChange = { onUpdateNotificationPrefs(profile.notificationsEnabled, it) }
                            )
                        }
                    }
                }
            }

            // Future Cloud API Modular Proxy Architecture (Zero secrets!)
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Future Cloud API Relay", style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                                Text(
                                    stringResource(R.string.policy_no_secrets_notice),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        OutlinedTextField(
                            value = proxyUrl,
                            onValueChange = { proxyUrl = it },
                            label = { Text("Optional HTTPS backend proxy URL") },
                            placeholder = { Text("https://api.yourdomain.com/") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("proxy_url_input")
                        )
                        Button(
                            onClick = { onSaveProxyUrl(proxyUrl) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Proxy Endpoint")
                        }
                    }
                }
            }

            item {
                Text("Gateway Readiness", style = MaterialTheme.typography.titleMedium)
            }

            items(gatewayStatuses) { status ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChannelBadge(channel = status.channel, compact = true)
                            Text(
                                status.modeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (status.isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(status.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Compliance Checklist Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Official Messaging Policies", style = MaterialTheme.typography.titleMedium)
                        }
                        PolicyRow("Manual confirmation keeps you in control of every external message sent.")
                        PolicyRow("Only remind contacts who explicitly opted in to WhatsApp or Telegram updates.")
                        PolicyRow("Automated WhatsApp Business messages require approved Meta templates via a secure server.")
                        PolicyRow("No API keys, Meta access tokens, or Telegram bot tokens are stored inside this APK.")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun PolicyRow(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
