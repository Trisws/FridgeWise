package com.example.fridgewise.data.repository

import kotlinx.coroutines.flow.StateFlow

/** User preferences (US-4). */
interface SettingsRepository {
    /** Whether the daily expiry reminder is enabled. Defaults to `true`. */
    val remindersEnabled: StateFlow<Boolean>
    fun setRemindersEnabled(enabled: Boolean)
}
