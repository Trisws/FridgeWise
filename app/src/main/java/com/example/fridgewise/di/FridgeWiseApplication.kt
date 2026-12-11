package com.example.fridgewise.di

import android.app.Application
import androidx.work.Configuration
import com.example.fridgewise.work.FridgeWiseWorkerFactory

class FridgeWiseApplication : Application(), Configuration.Provider {
    lateinit var container: AppContainer

    // On-demand WorkManager initialisation (default initializer removed in the manifest), so the
    // worker factory can use the container created in onCreate.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(FridgeWiseWorkerFactory(container))
            .build()

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this, cloudAssistantEnabled = FirebaseSetup.init(this))
        container.reminderScheduler.sync(container.settingsRepository.remindersEnabled.value) // AC 4.1
    }
}
