package com.vimalchaudhary07.neurogenai.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class AppLockManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val prefs: DataStore<Preferences>,
) {
    sealed class LockState {
        data object Locked : LockState()
        data object Unlocked : LockState()
    }

    private val _lockState = MutableStateFlow<LockState>(LockState.Locked)
    val lockState: StateFlow<LockState> = _lockState.asStateFlow()

    fun unlock() {
        _lockState.value = LockState.Unlocked
    }

    fun lock() {
        _lockState.value = LockState.Locked
    }

    fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    suspend fun hasPinSet(): Boolean =
        prefs.data.map { preferences -> preferences[PIN_HASH_KEY] != null }.first()

    suspend fun validatePin(enteredPin: String): Boolean {
        val storedHash = prefs.data.map { preferences -> preferences[PIN_HASH_KEY] }.first()
        return storedHash != null && storedHash == enteredPin.sha256()
    }

    suspend fun savePin(pin: String) {
        prefs.edit { preferences -> preferences[PIN_HASH_KEY] = pin.sha256() }
    }

    companion object {
        val PIN_HASH_KEY = stringPreferencesKey("pin_hash")
    }
}

private fun String.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(toByteArray(Charsets.UTF_8))
    return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
}
