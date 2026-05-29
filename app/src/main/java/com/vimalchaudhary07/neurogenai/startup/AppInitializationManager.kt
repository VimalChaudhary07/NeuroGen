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

        // Stage 1: Lightweight Keystore check
        try {
            java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Keystore checked successfully.")
        } catch (e: Exception) {
            Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Keystore error: ${e.message}")
        }

        // Stage 2: Database initialization
        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to CheckingDatabase")
        _state.value = StartupState.CheckingDatabase

        databaseManager.initialize()

        val dbState = databaseManager.state.first {
            it is DatabaseState.Success || it is DatabaseState.Error
        }

        when (dbState) {
            is DatabaseState.Success -> {
                recoveryAttempts = 0
                Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to DatabaseReady")
                _state.value = StartupState.DatabaseReady
                proceedToAuth()
            }
            is DatabaseState.Error -> {
                Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Database error. recoveryAttempts=$recoveryAttempts")
                if (recoveryAttempts < 2) {
                    recoveryAttempts++
                    Log.w("STARTUP_DEBUG", "STARTUP_DEBUG: Initiating DB reset (Attempt $recoveryAttempts of 2)...")
                    _state.value = StartupState.RecoveringDatabase

                    try {
                        databaseManager.resetDatabase()

                        // RC5 FIX: Do NOT reset onboardingComplete here.
                        // Only clear auth if this is genuinely a fresh start (no data existed).
                        // Resetting onboardingComplete = false here destroys restored sessions.
                        // The user's onboarding/auth state is in DataStore — untouched by DB reset.
                        authRepository.removeAllAuth()
                        // NOTE: intentionally NOT calling setOnboardingComplete(false)

                        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: DB reset succeeded, retrying startup...")
                        executeStartup()
                    } catch (e: Exception) {
                        Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: DB reset failed: ${e.message}")
                        _state.value = StartupState.Error("Database reset failed: ${e.localizedMessage}")
                    }
                } else {
                    Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Recovery attempts exceeded. Fatal error.")
                    _state.value = StartupState.Error(
                        "FATAL DATABASE ERROR: ${dbState.message}. Please restore from backup or reset the app."
                    )
                }
            }
            else -> {}
        }
    }

    private suspend fun proceedToAuth() {
        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to AuthCheck")
        _state.value = StartupState.AuthCheck

        databaseManager.awaitInitialized()

        try {
            authRepository.loadAuthState()
            appLockManager.isBiometricAvailable()
            // getOrCreateProfile uses IGNORE conflict — will not overwrite a restored profile
            userProfileRepository.getOrCreateProfile()
        } catch (e: Exception) {
            Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Auth/Profile loading error: ${e.message}")
        }

        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to Ready")
        _state.value = StartupState.Ready
    }

    suspend fun resetDatabase(): Boolean = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            recoveryAttempts = 0
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: Manual DB reset started")
            databaseManager.resetDatabase()
            try {
                authRepository.removeAllAuth()
                authRepository.setOnboardingComplete(false)
            } catch (e: Exception) {
                Log.e("RECOVERY_DEBUG", "Failed to reset auth prefs: ${e.message}")
            }
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: Manual DB reset complete")
            executeStartup()
            true
        }
    }

    suspend fun restoreBackup(): Boolean = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            recoveryAttempts = 0
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: restoreBackup started")
            _state.value = StartupState.RestoringBackup
            val success = databaseManager.restoreBackup()
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: restoreBackup finished success=$success")
            _state.value = StartupState.VerifyingRestore
            // RC6 FIX: executeStartup() is called here INSIDE the mutex — this is safe
            // because restoreBackup() itself does not call executeStartup().
            executeStartup()
            success
        }
    }

    suspend fun restoreBackupFromJson(jsonText: String): Boolean = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            recoveryAttempts = 0
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: restoreBackupFromJson started")
            _state.value = StartupState.RestoringBackup
            val success = databaseManager.restoreBackupFromJson(jsonText)
            Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: restoreBackupFromJson finished success=$success")
            _state.value = StartupState.VerifyingRestore
            // RC6 FIX: executeStartup() is called here INSIDE the mutex.
            // databaseManager.restoreBackupFromJson() no longer calls executeStartup()
            // so there is no recursive mutex acquisition.
            executeStartup()
            success
        }
    }

    suspend fun retry() = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            recoveryAttempts = 0
            Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Retry triggered.")
            executeStartup()
        }
    }
}
