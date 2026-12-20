package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dayFlowDataStore: DataStore<Preferences> by preferencesDataStore(name = "dayflow_prefs")

data class UserProfile(
    val displayName: String = "Alex Morgan",
    val email: String = "alex.morgan@dayflow.app",
    val role: String = "Project Lead",
    val defaultLeadTimeMinutes: Int = 30,
    val defaultTemplateStyle: MessageTemplateStyle = MessageTemplateStyle.CONCISE,
    val notificationsEnabled: Boolean = true,
    val requireConsentConfirmation: Boolean = true,
    val backendProxyBaseUrl: String = "",
    val hasSeededInitialData: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val EMAIL = stringPreferencesKey("email")
        val ROLE = stringPreferencesKey("role")
        val DEFAULT_LEAD_TIME = intPreferencesKey("default_lead_time_minutes")
        val DEFAULT_TEMPLATE = stringPreferencesKey("default_template_style")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REQUIRE_CONSENT_CONFIRMATION = booleanPreferencesKey("require_consent_confirmation")
        val BACKEND_PROXY_URL = stringPreferencesKey("backend_proxy_base_url")
        val HAS_SEEDED = booleanPreferencesKey("has_seeded_initial_data")
    }

    val userProfile: Flow<UserProfile> = context.dayFlowDataStore.data.map { prefs ->
        UserProfile(
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Alex Morgan",
            email = prefs[Keys.EMAIL] ?: "alex.morgan@dayflow.app",
            role = prefs[Keys.ROLE] ?: "Project Lead",
            defaultLeadTimeMinutes = prefs[Keys.DEFAULT_LEAD_TIME] ?: 30,
            defaultTemplateStyle = prefs[Keys.DEFAULT_TEMPLATE]
                ?.let { runCatching { MessageTemplateStyle.valueOf(it) }.getOrNull() }
                ?: MessageTemplateStyle.CONCISE,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            requireConsentConfirmation = prefs[Keys.REQUIRE_CONSENT_CONFIRMATION] ?: true,
            backendProxyBaseUrl = prefs[Keys.BACKEND_PROXY_URL] ?: "",
            hasSeededInitialData = prefs[Keys.HAS_SEEDED] ?: false
        )
    }

    suspend fun updateProfile(
        displayName: String,
        email: String,
        role: String,
        defaultLeadTimeMinutes: Int,
        defaultTemplateStyle: MessageTemplateStyle
    ) {
        context.dayFlowDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName.trim().ifEmpty { "Alex Morgan" }
            prefs[Keys.EMAIL] = email.trim()
            prefs[Keys.ROLE] = role.trim()
            prefs[Keys.DEFAULT_LEAD_TIME] = defaultLeadTimeMinutes.coerceIn(0, 1440)
            prefs[Keys.DEFAULT_TEMPLATE] = defaultTemplateStyle.name
        }
    }

    suspend fun updateNotificationPreferences(
        notificationsEnabled: Boolean,
        requireConsentConfirmation: Boolean
    ) {
        context.dayFlowDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
            prefs[Keys.REQUIRE_CONSENT_CONFIRMATION] = requireConsentConfirmation
        }
    }

    suspend fun updateBackendProxyUrl(url: String) {
        context.dayFlowDataStore.edit { prefs ->
            prefs[Keys.BACKEND_PROXY_URL] = url.trim()
        }
    }

    suspend fun markSeeded() {
        context.dayFlowDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED] = true
        }
    }
}
