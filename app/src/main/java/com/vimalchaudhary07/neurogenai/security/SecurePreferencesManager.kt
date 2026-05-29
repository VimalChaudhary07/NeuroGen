package com.vimalchaudhary07.neurogenai.security

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val TAG = "SecurePrefs"

/**
 * Single source of truth for all persistent auth preferences.
 * All operations are suspend functions — call from Dispatchers.IO.
 *
 * Stored in DataStore (cleared on uninstall / Clear Data).
 * Defaults: hasPinSet=false, biometricEnabled=false — never true by default.
 */
@Singleton
class SecurePreferencesManager @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    // ── Keys ─────────────────────────────────────────────────────────────────

    private val PIN_HASH_KEY        = stringPreferencesKey("auth_pin_hash")
    private val BIOMETRIC_ENABLED   = booleanPreferencesKey("auth_biometric_enabled")
    private val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

    // ── Onboarding ───────────────────────────────────────────────────────────

    /** Returns true if the user has completed initial profile/model onboarding. */
    suspend fun isOnboardingComplete(): Boolean {
        val result = dataStore.data.map { it[ONBOARDING_COMPLETE] ?: false }.first()
        Log.d(TAG, "isOnboardingComplete=$result")
        return result
    }

    /** Persists onboarding completion status. */
    suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[ONBOARDING_COMPLETE] = complete }
        Log.d(TAG, "onboardingComplete set to $complete")
    }

    // ── PIN ──────────────────────────────────────────────────────────────────

    /** Returns true only if a PIN hash has actually been saved. Never defaults to true. */
    suspend fun hasPinSet(): Boolean {
        val result = dataStore.data.map { it[PIN_HASH_KEY] != null }.first()
        Log.d(TAG, "hasPinSet=$result")
        return result
    }

    /** Validates the entered PIN against the stored hash. Returns false if no PIN set. */
    suspend fun validatePin(enteredPin: String): Boolean {
        val stored = dataStore.data.map { it[PIN_HASH_KEY] }.first()
        if (stored == null) {
            Log.w(TAG, "validatePin called but no PIN stored")
            return false
        }
        return stored == enteredPin.sha256()
    }

    /** Saves a new PIN hash. Overwrites any existing PIN. */
    suspend fun savePin(pin: String) {
        dataStore.edit { it[PIN_HASH_KEY] = pin.sha256() }
        Log.d(TAG, "PIN saved (hash stored)")
    }

    /** Deletes the stored PIN hash. hasPinSet() will return false after this. */
    suspend fun clearPin() {
        dataStore.edit { it.remove(PIN_HASH_KEY) }
        Log.d(TAG, "PIN cleared")
    }

    // ── Biometric ────────────────────────────────────────────────────────────

    /** Returns true only if the user explicitly enabled biometric. Never defaults to true. */
    suspend fun getBiometricEnabled(): Boolean {
        val result = dataStore.data.map { it[BIOMETRIC_ENABLED] ?: false }.first()
        Log.d(TAG, "biometricEnabled=$result")
        return result
    }

    /** Persist the biometric enabled flag. */
    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { it[BIOMETRIC_ENABLED] = enabled }
        Log.d(TAG, "biometricEnabled set to $enabled")
    }

    // ── Backup / Restore helpers ──────────────────────────────────────────────

    /**
     * Returns the raw SHA-256 PIN hash for backup purposes.
     * Never returns the plain PIN — only the stored hash.
     */
    suspend fun getRawPinHash(): String? =
        dataStore.data.map { it[PIN_HASH_KEY] }.first()

    /**
     * Restores a raw SHA-256 PIN hash directly from a backup.
     * Does NOT re-hash — stores the already-hashed value as-is.
     */
    suspend fun setRawPinHash(hash: String) {
        dataStore.edit { it[PIN_HASH_KEY] = hash }
        Log.d(TAG, "PIN hash restored from backup")
    }

    // ── Reset ────────────────────────────────────────────────────────────────

    /** Wipes ALL auth preferences. Used when user removes PIN or auth is corrupted. */
    suspend fun clearAll() {
        dataStore.edit {
            it.remove(PIN_HASH_KEY)
            it.remove(BIOMETRIC_ENABLED)
        }
        Log.d(TAG, "All auth preferences cleared")
    }
}

// ── Crypto ───────────────────────────────────────────────────────────────────

internal fun String.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}
