package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.model.AuthUiState
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import com.vimalchaudhary07.neurogenai.security.AppLockManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val appLockManager: AppLockManager,
    private val userProfileRepository: UserProfileRepository,
) : ViewModel(), IAuthViewModel {
    private val _uiState = MutableStateFlow(AuthUiState())
    override val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkBiometricStatus()
        viewModelScope.launch {
            val profile = userProfileRepository.getOrCreateProfile()
            _uiState.value = _uiState.value.copy(
                userName = profile.name,
                tonePreference = profile.tonePreference,
                hasPinSet = appLockManager.hasPinSet(),
                isSetupComplete = appLockManager.hasPinSet(),
            )
        }
    }

    override fun checkBiometricStatus() {
        _uiState.value = _uiState.value.copy(
            biometricAvailable = appLockManager.isBiometricAvailable(),
            biometricEnrolled = appLockManager.isBiometricAvailable(),
        )
    }

    override fun unlock() {
        appLockManager.unlock()
        _uiState.value = _uiState.value.copy(isLocked = false, isAuthenticating = false, pinError = false)
    }

    override fun lock() {
        appLockManager.lock()
        _uiState.value = _uiState.value.copy(isLocked = true)
    }

    override fun onBiometricResult(success: Boolean) {
        if (success) {
            unlock()
        } else {
            _uiState.value = _uiState.value.copy(isAuthenticating = false, pinError = true)
        }
    }

    override fun submitPin(pin: String) {
        viewModelScope.launch {
            // Reset error first so the UI LaunchedEffect fires again on repeated wrong attempts
            _uiState.value = _uiState.value.copy(pinError = false)
            val valid = appLockManager.validatePin(pin)
            if (valid) {
                unlock()
            } else {
                _uiState.value = _uiState.value.copy(pinError = true)
            }
        }
    }

    override fun setupProfile(name: String, tonePreference: String) {
        viewModelScope.launch {
            userProfileRepository.updateProfileBasics(name, tonePreference)
            _uiState.value = _uiState.value.copy(
                userName = name.trim(),
                tonePreference = tonePreference,
                errorMessage = null,
            )
        }
    }

    override fun setupPin(pin: String) {
        viewModelScope.launch {
            appLockManager.savePin(pin)
            _uiState.value = _uiState.value.copy(hasPinSet = true, pinError = false, isSetupComplete = true)
        }
    }

    override fun setupBiometric(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            biometricAvailable = enabled && appLockManager.isBiometricAvailable(),
            biometricEnrolled = enabled && appLockManager.isBiometricAvailable(),
        )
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
}
