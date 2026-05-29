package com.vimalchaudhary07.neurogenai.startup

import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StartupCoordinator @Inject constructor(
    private val initializationManager: AppInitializationManager,
) {
    val state: StateFlow<StartupState> = initializationManager.state

    fun start() {
        initializationManager.startInitialization()
    }

    suspend fun resetDatabase(): Boolean {
        return initializationManager.resetDatabase()
    }

    suspend fun restoreBackup(): Boolean {
        return initializationManager.restoreBackup()
    }

    /** Restores from JSON text already read from a SAF-picked file URI. */
    suspend fun restoreBackupFromJson(jsonText: String): Boolean {
        return initializationManager.restoreBackupFromJson(jsonText)
    }

    suspend fun retry() {
        initializationManager.retry()
    }
}
