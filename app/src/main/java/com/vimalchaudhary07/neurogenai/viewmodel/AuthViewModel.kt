package com.vimalchaudhary07.neurogenai.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.model.AuthUiState
import com.vimalchaudhary07.neurogenai.repository.AuthRepository
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import com.vimalchaudhary07.neurogenai.security.AppLockManager
import dagger.hilt.android.lifecycle.HiltViewModel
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
    private val authRepository: AuthRepository,
    private val appLockManager: AppLockManager,
    private val userProfileRepository: UserProfileRepository,
) : ViewModel(), IAuthViewModel {

    private val _uiState = MutableStateFlow(AuthUiState())
    override val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        // Load all auth state on IO — never block the main thread.
        // Sets isStateLoaded=true when done so the NavGraph can route safely.
        viewModelScope.launch(Dispatchers.IO) {
            val authResult = authRepository.loadAuthState()
            val biometricAvailable = appLockManager.isBiometricAvailable()
            val profile = try { userProfileRepository.getOrCreateProfile() } catch (e: Exception) { null }

            _uiState.value = _uiState.value.copy(
                isStateLoaded = true,
                hasPinSet = authResult.hasPinSet,
                biometricEnabled = authResult.biometricEnabled,
                biometricAvailable = biometricAvailable,
                // Only lock if a PIN actually exists
                isLocked = authResult.hasPinSet,
                isSetupComplete = authResult.onboardingComplete,
                userName = profile?.name ?: "",
                tonePreference = profile?.tonePreference ?: "warm",
            )

            Log.d(TAG, "AUTH_DEBUG: hasPinSet=${authResult.hasPinSet} | biometricEnabled=${authResult.biometricEnabled} | biometricAvailable=$biometricAvailable | keystoreResult=${authResult.keystoreValidationResult} | onboardingComplete=${authResult.onboardingComplete}")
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
        _uiState.value = _uiState.value.copy(
            userAge = age,
            userGender = gender,
            userGoals = goals,
            userConditions = conditions,
            therapyStyle = therapyStyle,
            isProfileComplete = _uiState.value.userName.isNotBlank() && age != null,
        )
    }

    override fun connectWearable(wearableId: String?) {
        _uiState.value = _uiState.value.copy(connectedWearable = wearableId)
    }

    override fun completeOnboarding() {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.setOnboardingComplete(true)
            _uiState.value = _uiState.value.copy(isSetupComplete = true)
            Log.d(TAG, "Onboarding complete saved")
        }
    }
}
