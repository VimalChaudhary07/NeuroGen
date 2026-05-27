package com.vimalchaudhary07.neurogenai.repository

import android.content.Context
import android.util.Log
import com.vimalchaudhary07.neurogenai.security.KeystoreManager
import com.vimalchaudhary07.neurogenai.security.KeystoreValidationResult
import com.vimalchaudhary07.neurogenai.security.SecurePreferencesManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "AuthRepository"

/**
 * Single source of truth for authentication state.
 *
 * All operations are suspend functions running on Dispatchers.IO (enforced by callers).
 * No state is held here — all state lives in DataStore (via SecurePreferencesManager)
 * or in the Android Keystore (via KeystoreManager).
 *
 * IMPORTANT: Defaults are always SAFE (false/null). Never assume a PIN exists.
 */
@Singleton
class AuthRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val prefs: SecurePreferencesManager,
    private val keystoreManager: KeystoreManager,
) {
    /**
     * Loads all auth state from disk and validates Keystore consistency.
     * Call this ONCE on startup from Dispatchers.IO.
     *
     * Returns a [AuthLoadResult] with the validated, corrected auth state.
     */
    suspend fun loadAuthState(): AuthLoadResult {
        val hasPinSet = prefs.hasPinSet()
        val biometricEnabled = prefs.getBiometricEnabled()
        val onboardingComplete = prefs.isOnboardingComplete()

        Log.d(TAG, "loadAuthState: hasPinSet=$hasPinSet biometricEnabled=$biometricEnabled onboardingComplete=$onboardingComplete")

        // Validate keystore vs DataStore consistency and fix any issues
        val keystoreResult = keystoreManager.validateAndCleanup(hasPinSet, biometricEnabled)

        // If biometric was auto-disabled due to corrupted keystore, persist that
        val finalBiometricEnabled = when (keystoreResult) {
            KeystoreValidationResult.BiometricDisabledCorrupted -> {
                prefs.setBiometricEnabled(false)
                Log.w(TAG, "Auto-disabled biometric due to corrupted keystore")
                false
            }
            else -> biometricEnabled
        }

        val result = AuthLoadResult(
            hasPinSet = hasPinSet,
            biometricEnabled = finalBiometricEnabled,
            keystoreValidationResult = keystoreResult,
            onboardingComplete = onboardingComplete,
        )

        Log.d(TAG, "AUTH_DEBUG: hasPinSet=${result.hasPinSet} | biometricEnabled=${result.biometricEnabled} | keystoreResult=$keystoreResult | onboardingComplete=$onboardingComplete")
        return result
    }

    // ── PIN operations ────────────────────────────────────────────────────────

    suspend fun savePin(pin: String) {
        prefs.savePin(pin)
        Log.d(TAG, "PIN saved")
    }

    suspend fun validatePin(enteredPin: String): Boolean {
        return prefs.validatePin(enteredPin)
    }

    suspend fun clearPin() {
        prefs.clearPin()
        Log.d(TAG, "PIN cleared")
    }

    // ── Biometric operations ──────────────────────────────────────────────────

    /**
     * Enables biometric: creates Keystore key + persists flag.
     * Only call after confirming biometric is available via BiometricManager.
     */
    suspend fun enableBiometric() {
        val keyCreated = keystoreManager.createBiometricKey()
        if (keyCreated) {
            prefs.setBiometricEnabled(true)
            Log.d(TAG, "Biometric enabled")
        } else {
            Log.e(TAG, "Failed to create biometric key — biometric NOT enabled")
        }
    }

    /**
     * Disables biometric: deletes Keystore key + clears flag.
     */
    suspend fun disableBiometric() {
        keystoreManager.deleteBiometricKey()
        prefs.setBiometricEnabled(false)
        Log.d(TAG, "Biometric disabled")
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        prefs.setOnboardingComplete(complete)
    }

    // ── Full reset ────────────────────────────────────────────────────────────

    /**
     * Removes all authentication: PIN, biometric key, and all prefs.
     * After this, the app opens directly without any auth prompt.
     */
    suspend fun removeAllAuth() {
        prefs.clearAll()
        keystoreManager.deleteBiometricKey()
        Log.d(TAG, "All authentication removed — app will open without auth")
    }
}

data class AuthLoadResult(
    val hasPinSet: Boolean,
    val biometricEnabled: Boolean,
    val keystoreValidationResult: KeystoreValidationResult,
    val onboardingComplete: Boolean,
)
