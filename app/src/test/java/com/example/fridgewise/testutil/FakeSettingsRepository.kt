package com.example.fridgewise.testutil

import com.example.fridgewise.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** In-memory [SettingsRepository]; reminders are enabled by default. */
class FakeSettingsRepository(initial: Boolean = true) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val remindersEnabled: StateFlow<Boolean> = state
    override var notificationPermissionAsked: Boolean = false

    override fun setRemindersEnabled(enabled: Boolean) {
        state.value = enabled
    }
}
