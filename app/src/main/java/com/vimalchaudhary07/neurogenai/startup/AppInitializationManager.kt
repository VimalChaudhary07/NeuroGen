package com.vimalchaudhary07.neurogenai.startup

import android.util.Log
import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import com.vimalchaudhary07.neurogenai.data.room.DatabaseState
import com.vimalchaudhary07.neurogenai.repository.AuthRepository
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import com.vimalchaudhary07.neurogenai.security.AppLockManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppInitializationManager @Inject constructor(
    private val databaseManager: DatabaseManager,
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository,
    private val appLockManager: AppLockManager,
) {
    private val _state = MutableStateFlow<StartupState>(StartupState.Initializing)
    val state: StateFlow<StartupState> = _state.asStateFlow()

    private val startupMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var recoveryAttempts = 0

    fun startInitialization() {
        scope.launch {
            startupMutex.withLock {
                if (_state.value is StartupState.Ready) {
                    Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Already initialized.")
                    return@launch
                }
                executeStartup()
            }
        }
    }

    private suspend fun executeStartup() {
        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to Initializing")
        _state.value = StartupState.Initializing

        // Stage 1: Lightweight checks (KeyStore responsive)
        try {
            val keystore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Keystore checked successfully.")
        } catch (e: Exception) {
            Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Keystore error: ${e.message}")
        }

        // Stage 2: Database validation
        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to CheckingDatabase")
        _state.value = StartupState.CheckingDatabase

        databaseManager.initialize()

        // Wait for databaseManager state to settle (Success or Error)
        val dbState = databaseManager.state.first { 
            it is DatabaseState.Success || it is DatabaseState.Error 
        }

        when (dbState) {
            is DatabaseState.Success -> {
                recoveryAttempts = 0 // Reset attempts on successful boot
                Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to DatabaseReady")
                _state.value = StartupState.DatabaseReady
                proceedToAuth()
            }
            is DatabaseState.Error -> {
                Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Database validation failed. recoveryAttempts=$recoveryAttempts")
                if (recoveryAttempts < 2) {
                    recoveryAttempts++
                    Log.w("STARTUP_DEBUG", "STARTUP_DEBUG: Initiating automatic database reset for recovery (Attempt $recoveryAttempts of 2)...")
                    _state.value = StartupState.RecoveringDatabase
                    
                    try {
                        databaseManager.resetDatabase()
                        
                        // Clear auth preferences and onboarding states cleanly
                        authRepository.removeAllAuth()
                        authRepository.setOnboardingComplete(false)
                        
                        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Reset succeeded, retrying startup...")
                        executeStartup()
                    } catch (e: Exception) {
                        Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Reset failed: ${e.message}")
                        _state.value = StartupState.Error("Database reset failed during recovery: ${e.localizedMessage}")
                    }
                } else {
                    Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Recovery attempts exceeded limit. Displaying Fatal Recovery Screen.")
                    _state.value = StartupState.RecoveringDatabase
                    _state.value = StartupState.Error(
                        "FATAL DATABASE SECURITY ALERT: ${dbState.message}. To safeguard your privacy, your storage has been quarantined. Please restore from a secure local JSON backup or perform a complete reset."
                    )
                }
            }
            else -> {}
        }
    }

    private suspend fun proceedToAuth() {
        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to AuthCheck")
        _state.value = StartupState.AuthCheck

        // Wait for DB completely active
        databaseManager.awaitInitialized()

        try {
            authRepository.loadAuthState()
            appLockManager.isBiometricAvailable()
            userProfileRepository.getOrCreateProfile()
        } catch (e: Exception) {
            Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Auth/Profile loading error: ${e.message}")
        }

        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to Ready")
        _state.value = StartupState.Ready
    }

    suspend fun resetDatabase(): Boolean = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            recoveryAttempts = 0 // Reset attempt counter on manual reset
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: recoveryStarted - initiating reset")
            databaseManager.resetDatabase()
            
            // Clear auth preferences and onboarding states cleanly
            try {
                authRepository.removeAllAuth()
                authRepository.setOnboardingComplete(false)
            } catch (e: Exception) {
                Log.e("RECOVERY_DEBUG", "Failed to reset auth preferences: ${e.message}")
            }
            
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: recoveryCompleted - reset succeeded")
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: recoveryFlagsCleared - restarting startup")
            
            // Restart initialization cleanly
            executeStartup()
            true
        }
    }

    suspend fun restoreBackup(): Boolean = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            recoveryAttempts = 0 // Reset attempt counter on manual restore
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: recoveryStarted - initiating restore")
            val success = databaseManager.restoreBackup()
            
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: recoveryCompleted - restore finished")
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: recoveryFlagsCleared - restarting startup")
            
            // Restart initialization cleanly
            executeStartup()
            success
        }
    }

    suspend fun restoreBackupFromJson(jsonText: String): Boolean = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            recoveryAttempts = 0
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: restoreBackupFromJson - starting")
            val success = databaseManager.restoreBackupFromJson(jsonText)
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: restoreBackupFromJson - success=$success")
            executeStartup()
            success
        }
    }

    suspend fun retry() = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            recoveryAttempts = 0 // Reset attempt counter on manual retry
            Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Retry triggered.")
            executeStartup()
        }
    }
}
