package com.vimalchaudhary07.neurogenai.model

/**
 * Represents the complete authentication UI state.
 *
 * SAFE DEFAULTS: All auth flags default to false/null.
 * The ViewModel sets real values after loading from [AuthRepository].
 *
 * STATE MACHINE:
 *  hasPinSet=false → open directly (no auth prompt at all)
 *  hasPinSet=true + biometricEnabled=false → show PIN screen only
 *  hasPinSet=true + biometricEnabled=true  → show biometric first, fallback to PIN
 */
data class AuthUiState(
    // True once AuthViewModel finished reading from disk. NavGraph waits for this.
    val isStateLoaded: Boolean = false,

    // ── Lock state ────────────────────────────────────────────────────────────
    val isLocked: Boolean = false,          // false = not locked until we know a PIN exists
    val hasPinSet: Boolean = false,         // false = fresh install
    val pinError: Boolean = false,

    // ── Biometric ─────────────────────────────────────────────────────────────
    val biometricEnabled: Boolean = false,  // false = user hasn't enabled fingerprint
    val biometricAvailable: Boolean = false, // hardware + enrollments present on this device

    // ── UI flow ───────────────────────────────────────────────────────────────
    val isAuthenticating: Boolean = false,
    val errorMessage: String? = null,
    val isSetupComplete: Boolean = false,

    // ── Profile ───────────────────────────────────────────────────────────────
    val userName: String = "",
    val tonePreference: String = "warm",
    val userAge: Int? = null,
    val userGender: String? = null,
    val userGoals: List<String> = emptyList(),
    val userConditions: List<String> = emptyList(),
    val therapyStyle: String = "supportive",
    val connectedWearable: String? = null,
    val isProfileComplete: Boolean = false,

    // ── One-shot events ───────────────────────────────────────────────────────
    // Set to true after a successful import/restore so NavGraph can navigate.
    // Must be reset to false after consumption.
    val restoreSuccess: Boolean = false,

    // True while an import/restore operation is in progress.
    val isRestoring: Boolean = false,
)
