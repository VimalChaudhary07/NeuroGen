package com.vimalchaudhary07.neurogenai.model

data class AuthUiState(
    val isLocked: Boolean = true,
    val biometricAvailable: Boolean = false,
    val biometricEnrolled: Boolean = false,
    val isAuthenticating: Boolean = false,
    val errorMessage: String? = null,
    val userName: String = "",
    val tonePreference: String = "warm",
    val hasPinSet: Boolean = false,
    val pinError: Boolean = false,
    val isSetupComplete: Boolean = false,
)
