package com.vimalchaudhary07.neurogenai

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NeuroGenApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            System.loadLibrary("sqlcipher")
        } catch (e: UnsatisfiedLinkError) {
            // Fallback: SQLCipher library could not be loaded, which will bubble up if used
        }
    }
}
