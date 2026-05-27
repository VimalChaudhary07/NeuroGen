package com.vimalchaudhary07.neurogenai

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NeuroGenApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // SQLCipher native library is loaded by DatabaseModule.provideDatabase()
        // via Net.sqlcipher.database.SQLiteDatabase.loadLibs(context) which is
        // guarded with @Synchronized and runs on a background thread via Hilt.
        // Loading it here on the main thread was a duplicate call that contributed
        // to startup lag and a race condition with the DatabaseModule initialization.
    }
}
