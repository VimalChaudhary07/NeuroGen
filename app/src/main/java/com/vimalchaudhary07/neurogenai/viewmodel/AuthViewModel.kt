package com.vimalchaudhary07.neurogenai.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.model.AuthUiState
import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import com.vimalchaudhary07.neurogenai.data.room.DatabaseRecoveryManager
import com.vimalchaudhary07.neurogenai.data.room.DatabaseState
import com.vimalchaudhary07.neurogenai.startup.StartupCoordinator
import com.vimalchaudhary07.neurogenai.startup.StartupState
import com.vimalchaudhary07.neurogenai.repository.AuthRepository
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import com.vimalchaudhary07.neurogenai.security.AppLockManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AuthViewModel"

@HiltViewModel
class AuthViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    private val appLockManager: AppLockManager,
    private val userProfileRepository: UserProfileRepository,
    private val databaseManager: DatabaseManager,
    private val recoveryManager: DatabaseRecoveryManager,
    private val startupCoordinator: StartupCoordinator,
) : ViewModel(), IAuthViewModel {

    private val _uiState = MutableStateFlow(AuthUiState())
    override val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val databaseState: StateFlow<DatabaseState> = databaseManager.state
    override val startupState: StateFlow<StartupState> = startupCoordinator.state

    init {
        // Start the unified startup sequence through StartupCoordinator
        startupCoordinator.start()

        // Sync AuthUiState once the central state machine reaches Ready status
        viewModelScope.launch {
            startupCoordinator.state.collect { state ->
                when (state) {
                    is StartupState.Ready -> {
                        // DB, Keystore and Auth are healthy! Load final parameters
                        viewModelScope.launch(Dispatchers.IO) {
                            val authResult = authRepository.loadAuthState()
                            val biometricAvailable = appLockManager.isBiometricAvailable()
                            val profile = try { userProfileRepository.getOrCreateProfile() } catch (e: Exception) { null }

                            _uiState.value = _uiState.value.copy(
                                isStateLoaded = true,
                                hasPinSet = authResult.hasPinSet,
                                biometricEnabled = authResult.biometricEnabled,
                                biometricAvailable = biometricAvailable,
                                isLocked = authResult.hasPinSet,
                                isSetupComplete = authResult.onboardingComplete,
                                userName = profile?.name ?: "",
                                tonePreference = profile?.tonePreference ?: "warm",
                                userAge = profile?.age,
                                userGender = profile?.gender,
                                userGoals = profile?.goals?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                                userConditions = profile?.conditions?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                                therapyStyle = profile?.therapyStyle ?: "supportive",
                            )
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    // ── Security & Recovery Section ───────────────────────────────────────────

    override fun backupDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = recoveryManager.backupDatabase(context)
            withContext(Dispatchers.Main) {
                if (savedPath != null) {
                    android.widget.Toast.makeText(
                        context,
                        "Backup saved to: $savedPath",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                } else {
                    android.widget.Toast.makeText(
                        context,
                        "Backup failed. Could not write to storage.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun restoreBackup() {
        _uiState.value = _uiState.value.copy(isRestoring = true)
        viewModelScope.launch {
            val success = startupCoordinator.restoreBackup()
            withContext(Dispatchers.Main) {
                if (success) {
                    // Re-load the auth state so isSetupComplete reflects the restored data
                    val authResult = withContext(Dispatchers.IO) { authRepository.loadAuthState() }
                    val profile = try { withContext(Dispatchers.IO) { userProfileRepository.getOrCreateProfile() } } catch (e: Exception) { null }
                    _uiState.value = _uiState.value.copy(
                        isRestoring = false,
                        isStateLoaded = true,
                        hasPinSet = authResult.hasPinSet,
                        biometricEnabled = authResult.biometricEnabled,
                        biometricAvailable = appLockManager.isBiometricAvailable(),
                        isLocked = authResult.hasPinSet,
                        isSetupComplete = authResult.onboardingComplete,
                        userName = profile?.name ?: "",
                        tonePreference = profile?.tonePreference ?: "warm",
                        userAge = profile?.age,
                        userGender = profile?.gender,
                        userGoals = profile?.goals?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                        userConditions = profile?.conditions?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                        therapyStyle = profile?.therapyStyle ?: "supportive",
                        restoreSuccess = true,
                    )
                    android.widget.Toast.makeText(context, "Backup restored! Welcome back.", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    _uiState.value = _uiState.value.copy(isRestoring = false)
                    android.widget.Toast.makeText(context, "Restore failed. No valid backup found.", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun consumeRestoreSuccess() {
        _uiState.value = _uiState.value.copy(restoreSuccess = false)
    }

    /**
     * Restores from a URI the user explicitly picked via the SAF file picker.
     * No storage permissions needed — user intent grants access automatically.
     */
    override fun restoreFromUri(uri: Uri) {
        _uiState.value = _uiState.value.copy(isRestoring = true)
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    val jsonText = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: run {
                            Log.e(TAG, "restoreFromUri: Could not open input stream for URI: $uri")
                            return@withContext false
                        }
                    // Inject into a fresh DB
                    startupCoordinator.restoreBackupFromJson(jsonText)
                } catch (e: Exception) {
                    Log.e(TAG, "restoreFromUri: Exception reading URI: ${e.message}", e)
                    false
                }
            }
            withContext(Dispatchers.Main) {
                if (success) {
                    val authResult = withContext(Dispatchers.IO) { authRepository.loadAuthState() }
                    val profile = try { withContext(Dispatchers.IO) { userProfileRepository.getOrCreateProfile() } } catch (e: Exception) { null }
                    _uiState.value = _uiState.value.copy(
                        isRestoring = false,
                        isStateLoaded = true,
                        hasPinSet = authResult.hasPinSet,
                        biometricEnabled = authResult.biometricEnabled,
                        biometricAvailable = appLockManager.isBiometricAvailable(),
                        isLocked = authResult.hasPinSet,
                        isSetupComplete = authResult.onboardingComplete,
                        userName = profile?.name ?: "",
                        tonePreference = profile?.tonePreference ?: "warm",
                        userAge = profile?.age,
                        userGender = profile?.gender,
                        userGoals = profile?.goals?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                        userConditions = profile?.conditions?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                        therapyStyle = profile?.therapyStyle ?: "supportive",
                        restoreSuccess = true,
                    )
                    android.widget.Toast.makeText(context, "Backup restored! Welcome back.", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    _uiState.value = _uiState.value.copy(isRestoring = false)
                    android.widget.Toast.makeText(context, "Restore failed. The file may be invalid or corrupted.", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun exportUserData(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val profile = userProfileRepository.getOrCreateProfile()
                val json = """
                    {
                        "appName": "NeuroGen",
                        "exportTimestamp": ${System.currentTimeMillis()},
                        "profile": {
                            "name": "${profile.name}",
                            "age": ${profile.age ?: "null"},
                            "gender": "${profile.gender ?: "null"}",
                            "goals": "${profile.goals}",
                            "conditions": "${profile.conditions}",
                            "therapyStyle": "${profile.therapyStyle}"
                        }
                    }
                """.trimIndent()
                
                withContext(Dispatchers.Main) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val clip = android.content.ClipData.newPlainText("NeuroGen User Data", json)
                    clipboard.setPrimaryClip(clip)
                    android.widget.Toast.makeText(context, "User data exported & copied to clipboard!", android.widget.Toast.LENGTH_LONG).show()
                }
                Log.d("RECOVERY_DEBUG", "RECOVERY_DEBUG: User data exported successfully to clipboard.")
            } catch (e: Exception) {
                Log.e("RECOVERY_DEBUG", "Failed to export data: ${e.message}")
            }
        }
    }

    override fun resetDatabase() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isStateLoaded = false) // Trigger overlay loader
            val success = startupCoordinator.resetDatabase()
            _uiState.value = _uiState.value.copy(
                isSetupComplete = false,
                hasPinSet = false,
                biometricEnabled = false,
                isStateLoaded = true,
            )
            withContext(Dispatchers.Main) {
                if (success) {
                    android.widget.Toast.makeText(context, "Database reset completed successfully.", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Failed to reset database.", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun retryDatabase() {
        viewModelScope.launch {
            startupCoordinator.retry()
        }
    }

    override fun triggerEmergencyRecovery() {
        viewModelScope.launch {
            databaseManager.triggerEmergencyRecoveryForTesting()
        }
    }

    // ── Lock / Unlock ─────────────────────────────────────────────────────────

    override fun unlock() {
        appLockManager.unlock()
        _uiState.value = _uiState.value.copy(
            isLocked = false,
            isAuthenticating = false,
            pinError = false,
        )
        Log.d(TAG, "App unlocked")
    }

    override fun lock() {
        appLockManager.lock()
        _uiState.value = _uiState.value.copy(isLocked = true)
        Log.d(TAG, "App locked")
    }

    override fun onBiometricResult(success: Boolean) {
        if (success) unlock()
        else _uiState.value = _uiState.value.copy(isAuthenticating = false)
    }

    // ── PIN ───────────────────────────────────────────────────────────────────

    override fun submitPin(pin: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(pinError = false)
            val valid = withContext(Dispatchers.IO) { authRepository.validatePin(pin) }
            if (valid) unlock()
            else _uiState.value = _uiState.value.copy(pinError = true)
        }
    }

    override fun setupPin(pin: String) {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.savePin(pin)
            _uiState.value = _uiState.value.copy(
                hasPinSet = true,
                isSetupComplete = true,
                pinError = false,
                isLocked = false, // Just set up — don't lock immediately
            )
            Log.d(TAG, "PIN setup complete")
        }
    }

    /**
     * Removes all authentication.
     * After this, the app opens directly without any auth prompt.
     */
    override fun removePin() {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.removeAllAuth()
            appLockManager.unlock()
            _uiState.value = _uiState.value.copy(
                hasPinSet = false,
                biometricEnabled = false,
                isLocked = false,
                pinError = false,
            )
            Log.d(TAG, "All auth removed — app will open directly")
        }
    }

    // ── Biometric ─────────────────────────────────────────────────────────────

    override fun checkBiometricStatus() {
        _uiState.value = _uiState.value.copy(
            biometricAvailable = appLockManager.isBiometricAvailable(),
        )
    }

    /** Called from SecuritySetupScreen after PIN is set. */
    override fun setupBiometric(enabled: Boolean) {
        if (enabled) enableBiometric() else disableBiometric()
    }

    /** Enables biometric — creates keystore key and saves flag. */
    override fun enableBiometric() {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.enableBiometric()
            _uiState.value = _uiState.value.copy(biometricEnabled = true)
            Log.d(TAG, "Biometric enabled by user")
        }
    }

    /** Disables biometric — deletes keystore key and clears flag. */
    override fun disableBiometric() {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.disableBiometric()
            _uiState.value = _uiState.value.copy(biometricEnabled = false)
            Log.d(TAG, "Biometric disabled by user")
        }
    }

    // ── Profile ───────────────────────────────────────────────────────────────

    override fun setupProfile(name: String, tonePreference: String) {
        viewModelScope.launch(Dispatchers.IO) {
            userProfileRepository.updateProfileBasics(name, tonePreference)
            _uiState.value = _uiState.value.copy(
                userName = name.trim(),
                tonePreference = tonePreference,
                errorMessage = null,
            )
        }
    }

    override fun updateDetailedProfile(
        age: Int?,
        gender: String?,
        goals: List<String>,
        conditions: List<String>,
        therapyStyle: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            userProfileRepository.updateDetailedProfile(
                age = age,
                gender = gender,
                goals = goals,
                conditions = conditions,
                therapyStyle = therapyStyle
            )
            _uiState.value = _uiState.value.copy(
                userAge = age,
                userGender = gender,
                userGoals = goals,
                userConditions = conditions,
                therapyStyle = therapyStyle,
                isProfileComplete = _uiState.value.userName.isNotBlank() && age != null,
            )
        }
    }

    override fun connectWearable(wearableId: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            userProfileRepository.updateConnectedWearable(wearableId)
            _uiState.value = _uiState.value.copy(connectedWearable = wearableId)
        }
    }

    override fun completeOnboarding() {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.setOnboardingComplete(true)
            _uiState.value = _uiState.value.copy(isSetupComplete = true)
            Log.d(TAG, "Onboarding complete saved")
        }
    }
}
