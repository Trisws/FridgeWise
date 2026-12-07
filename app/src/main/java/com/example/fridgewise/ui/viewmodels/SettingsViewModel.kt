package com.example.fridgewise.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fridgewise.data.repository.SettingsRepository
import com.example.fridgewise.di.FridgeWiseApplication
import com.example.fridgewise.work.ReminderScheduler
import kotlinx.coroutines.flow.StateFlow

/** Settings screen (S4): reminder toggle persisted and synced with the periodic job (AC 4.4). */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler,
) : ViewModel() {

    val remindersEnabled: StateFlow<Boolean> = settingsRepository.remindersEnabled

    fun setRemindersEnabled(enabled: Boolean) {
        settingsRepository.setRemindersEnabled(enabled)
        scheduler.sync(enabled)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FridgeWiseApplication
                SettingsViewModel(app.container.settingsRepository, app.container.reminderScheduler)
            }
        }
    }
}
