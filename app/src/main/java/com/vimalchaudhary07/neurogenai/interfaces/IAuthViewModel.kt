package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.AuthUiState
import kotlinx.coroutines.flow.StateFlow

interface IAuthViewModel {
    val uiState: StateFlow<AuthUiState>
    val authUiState: StateFlow<AuthUiState>
        get() = uiState

    fun checkBiometricStatus()
    fun unlock()
    fun lock()
    fun onBiometricResult(success: Boolean) {
        if (success) unlock() else lock()
    }
    fun submitPin(pin: String) = Unit
    fun setupProfile(name: String, tonePreference: String) = Unit
    fun setupPin(pin: String) = Unit
    fun setupBiometric(enabled: Boolean) = Unit
}
