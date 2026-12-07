package com.example.fridgewise.di

import android.content.Context
import com.example.fridgewise.data.db.AppDatabase
import com.example.fridgewise.data.repository.FoodRepository
import com.example.fridgewise.data.repository.RoomFoodRepository
import java.time.Clock

/** Manual DI container. */
interface AppContainer {
    val foodRepository: FoodRepository
    val clock: Clock
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext
    private val database: AppDatabase by lazy { AppDatabase.build(appContext) }

    override val foodRepository: FoodRepository by lazy { RoomFoodRepository(database.foodItemDao()) }
    override val clock: Clock = Clock.systemDefaultZone()
}
