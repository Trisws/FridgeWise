package com.example.fridgewise.di

import android.content.Context
import android.util.Log
import com.example.fridgewise.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.appCheck

/** Manual Firebase init (no google-services plugin). Config comes from BuildConfig, filled from local.properties/CI. */
object FirebaseSetup {
    private const val TAG = "FirebaseSetup"

    /** Returns true when Firebase is configured and initialised; false means the assistant stays offline-only. */
    fun init(context: Context): Boolean {
        if (BuildConfig.FIREBASE_API_KEY.isBlank() ||
            BuildConfig.FIREBASE_APP_ID.isBlank() ||
            BuildConfig.FIREBASE_PROJECT_ID.isBlank()
        ) return false
        return try {
            val options = FirebaseOptions.Builder()
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .build()
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context, options)
            Firebase.appCheck.installAppCheckProviderFactory(AppCheckProviders.factory())
            true
        } catch (e: Exception) {
            Log.w(TAG, "Firebase init failed; assistant stays offline", e)
            false
        }
    }
}
