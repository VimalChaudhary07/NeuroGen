package com.vimalchaudhary07.neurogenai.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "KeystoreManager"

/**
 * Manages the Android Keystore key used to validate that biometric authentication
 * was properly set up. This key is separate from the DB encryption key.
 *
 * IMPORTANT: Android Keystore keys CAN survive uninstall on some devices.
 * We detect and clean up stale keys on startup via [validateAndCleanup].
 *
 * The biometric key entry acts as a "proof token" that biometric was enrolled
 * and configured on this install. If the DataStore says biometricEnabled=false
 * but the key exists, it's a stale key from a previous install → we delete it.
 */
@Singleton
class KeystoreManager @Inject constructor() {

    private val keyStore: KeyStore get() = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    /** Returns true if the biometric keystore entry exists. */
    fun biometricKeyExists(): Boolean {
        return try {
            keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)
        } catch (e: Exception) {
            Log.w(TAG, "Error checking biometric key existence: ${e.message}")
            false
        }
    }

    /**
     * Creates a biometric-bound AES key in the Android Keystore.
     * Called when the user enables biometric during setup or settings.
     */
    fun createBiometricKey(): Boolean {
        return try {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE,
            )
            val spec = KeyGenParameterSpec.Builder(
                BIOMETRIC_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false) // presence = biometric was enrolled at setup time
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
            Log.d(TAG, "Biometric key created successfully")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create biometric key: ${e.message}")
            false
        }
    }

    /**
     * Deletes the biometric keystore entry.
     * Called when: user disables biometric, removes PIN, or corrupted state is detected.
     */
    fun deleteBiometricKey() {
        try {
            if (keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
                keyStore.deleteEntry(BIOMETRIC_KEY_ALIAS)
                Log.d(TAG, "Biometric key deleted")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error deleting biometric key: ${e.message}")
        }
    }

    /**
     * Validates that the biometric key is usable (not corrupted or expired).
     * Returns false if the key exists but cannot be retrieved.
     */
    fun isBiometricKeyValid(): Boolean {
        return try {
            val entry = keyStore.getEntry(BIOMETRIC_KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            val valid = entry?.secretKey != null
            Log.d(TAG, "Biometric key valid=$valid")
            valid
        } catch (e: Exception) {
            Log.w(TAG, "Biometric key invalid or unreadable: ${e.message}")
            false
        }
    }

    /**
     * Called on every startup.
     *
     * Detects stale keys left from a previous install:
     * - If [hasPinSet]=false AND biometric key exists → stale key → delete it.
     * - If [biometricEnabled]=true AND biometric key missing/invalid → auto-disable biometric.
     *
     * @return [KeystoreValidationResult] describing what was found and fixed.
     */
    fun validateAndCleanup(hasPinSet: Boolean, biometricEnabled: Boolean): KeystoreValidationResult {
        val keyExists = biometricKeyExists()
        val keyValid = if (keyExists) isBiometricKeyValid() else false

        Log.d(TAG, "validateAndCleanup: hasPinSet=$hasPinSet biometricEnabled=$biometricEnabled keyExists=$keyExists keyValid=$keyValid")

        return when {
            // Fresh install: no PIN but stale key from previous install → clean up
            !hasPinSet && keyExists -> {
                deleteBiometricKey()
                Log.w(TAG, "Stale biometric key from previous install detected and deleted")
                KeystoreValidationResult.StaleKeyDeleted
            }

            // Biometric claimed enabled but key is missing or corrupted → auto-disable
            hasPinSet && biometricEnabled && (!keyExists || !keyValid) -> {
                deleteBiometricKey()
                Log.w(TAG, "Biometric enabled but key missing/invalid → disabling biometric")
                KeystoreValidationResult.BiometricDisabledCorrupted
            }

            // Everything is consistent
            else -> {
                Log.d(TAG, "Keystore state is consistent — no action needed")
                KeystoreValidationResult.Ok
            }
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE    = "AndroidKeyStore"
        const val BIOMETRIC_KEY_ALIAS         = "neurogenai_biometric_auth_key"
    }
}

sealed interface KeystoreValidationResult {
    /** No issues found. */
    data object Ok : KeystoreValidationResult
    /** Stale key from a previous install was found and deleted. */
    data object StaleKeyDeleted : KeystoreValidationResult
    /** Biometric was enabled but key was missing/corrupt → biometric auto-disabled. */
    data object BiometricDisabledCorrupted : KeystoreValidationResult
}
