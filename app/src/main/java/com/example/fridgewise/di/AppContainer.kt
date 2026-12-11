package com.example.fridgewise.di

import android.content.Context
import androidx.work.WorkManager
import com.example.fridgewise.assistant.AssistantService
import com.example.fridgewise.assistant.GeminiAssistantModel
import com.example.fridgewise.assistant.RuleBasedAssistantModel
import com.example.fridgewise.data.db.AppDatabase
import com.example.fridgewise.data.repository.FoodRepository
import com.example.fridgewise.data.repository.RoomFoodRepository
import com.example.fridgewise.data.repository.SettingsRepository
import com.example.fridgewise.data.repository.SharedPreferencesSettingsRepository
import com.example.fridgewise.work.AndroidReminderNotifier
import com.example.fridgewise.work.ReminderNotifier
import com.example.fridgewise.work.ReminderScheduler
import com.example.fridgewise.work.WorkManagerReminderScheduler
import java.time.Clock

/** Manual DI container. */
interface AppContainer {
    val foodRepository: FoodRepository
    val clock: Clock
    val settingsRepository: SettingsRepository
    val reminderNotifier: ReminderNotifier
    val reminderScheduler: ReminderScheduler
    val assistantService: AssistantService
}

/** [cloudAssistantEnabled]: Firebase was initialised, so the Gemini model may be used (else rule-based only). */
class DefaultAppContainer(context: Context, private val cloudAssistantEnabled: Boolean = false) : AppContainer {
    private val appContext = context.applicationContext
    private val database: AppDatabase by lazy { AppDatabase.build(appContext) }

    override val foodRepository: FoodRepository by lazy { RoomFoodRepository(database.foodItemDao()) }
    override val clock: Clock = Clock.systemDefaultZone()
    override val settingsRepository: SettingsRepository by lazy { SharedPreferencesSettingsRepository(appContext) }
    override val reminderNotifier: ReminderNotifier by lazy { AndroidReminderNotifier(appContext) }

    // Lazy: WorkManager must only be initialised after FridgeWiseApplication has created this container.
    override val reminderScheduler: ReminderScheduler by lazy {
        WorkManagerReminderScheduler(WorkManager.getInstance(appContext))
    }

    override val assistantService: AssistantService by lazy {
        AssistantService(
            repository = foodRepository,
            clock = clock,
            primary = if (cloudAssistantEnabled) GeminiAssistantModel() else null,
            fallback = RuleBasedAssistantModel(),
        )
    }
}
