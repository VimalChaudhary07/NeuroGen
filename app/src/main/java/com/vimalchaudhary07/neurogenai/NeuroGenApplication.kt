package com.vimalchaudhary07.neurogenai

import android.app.Application
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NeuroGenApplication : Application(), Configuration.Provider {
    override fun onCreate() {
        super.onCreate()
        try {
            System.loadLibrary("sqlcipher")
            android.util.Log.d("NeuroGenApplication", "SQLCipher native libraries loaded successfully.")
        } catch (e: Exception) {
            android.util.Log.e("NeuroGenApplication", "Failed to load SQLCipher native libraries", e)
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
}
