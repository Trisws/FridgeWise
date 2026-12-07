package com.example.fridgewise.di

import android.app.Application

class FridgeWiseApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
