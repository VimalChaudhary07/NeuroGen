package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.model.AuthUiState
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
) : ViewModel(), IAuthViewModel {
    private val _uiState = MutableStateFlow(AuthUiState())
    override val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkBiometricStatus()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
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
            val valid = appLockManager.validatePin(pin)
            if (valid) {
                unlock()
            } else {
                _uiState.value = _uiState.value.copy(pinError = true)
            }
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
}
