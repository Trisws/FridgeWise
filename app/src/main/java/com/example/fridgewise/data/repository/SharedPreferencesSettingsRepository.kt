package com.example.fridgewise.data.repository

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** [SettingsRepository] persisted in SharedPreferences so the choice survives restarts (AC 4.4). */
class SharedPreferencesSettingsRepository(context: Context) : SettingsRepository {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _remindersEnabled = MutableStateFlow(prefs.getBoolean(KEY_REMINDERS_ENABLED, DEFAULT_REMINDERS_ENABLED))
    override val remindersEnabled: StateFlow<Boolean> = _remindersEnabled.asStateFlow()

    override fun setRemindersEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REMINDERS_ENABLED, enabled) }
        _remindersEnabled.value = enabled
    }

    override var notificationPermissionAsked: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, false)
        set(value) = prefs.edit { putBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, value) }

    private companion object {
        const val PREFS_NAME = "fridgewise_settings"
        const val KEY_REMINDERS_ENABLED = "reminders_enabled"
        const val DEFAULT_REMINDERS_ENABLED = true
        const val KEY_NOTIFICATION_PERMISSION_ASKED = "notification_permission_asked"
    }
}
