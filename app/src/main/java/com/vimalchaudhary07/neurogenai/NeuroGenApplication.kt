package com.vimalchaudhary07.neurogenai

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NeuroGenApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            System.loadLibrary("sqlcipher")
            android.util.Log.d("NeuroGenApplication", "SQLCipher native libraries loaded successfully.")
        } catch (e: Exception) {
            android.util.Log.e("NeuroGenApplication", "Failed to load SQLCipher native libraries", e)
        }
    }
}
