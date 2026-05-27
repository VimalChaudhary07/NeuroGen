package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.AuthUiState
import kotlinx.coroutines.flow.StateFlow

interface IAuthViewModel {
    val uiState: StateFlow<AuthUiState>
    val authUiState: StateFlow<AuthUiState>
        get() = uiState

    // ── Lock / Unlock ─────────────────────────────────────────────────────────
    fun unlock()
    fun lock()
    fun onBiometricResult(success: Boolean) {
        if (success) unlock() else Unit
    }

    // ── PIN ───────────────────────────────────────────────────────────────────
    fun submitPin(pin: String) = Unit
    fun setupPin(pin: String) = Unit
    fun removePin() = Unit

    // ── Biometric ─────────────────────────────────────────────────────────────
    fun checkBiometricStatus() = Unit
    fun setupBiometric(enabled: Boolean) = Unit
    fun enableBiometric() = Unit
    fun disableBiometric() = Unit

    // ── Profile ───────────────────────────────────────────────────────────────
    fun setupProfile(name: String, tonePreference: String) = Unit
    fun updateDetailedProfile(
        age: Int?,
        gender: String?,
        goals: List<String>,
        conditions: List<String>,
        therapyStyle: String,
    ) = Unit
    fun connectWearable(wearableId: String?) = Unit

    // ── Onboarding ────────────────────────────────────────────────────────────
    fun completeOnboarding() = Unit
}
