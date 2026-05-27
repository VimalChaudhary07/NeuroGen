package com.vimalchaudhary07.neurogenai.security

import android.content.Context
import androidx.biometric.BiometricManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory lock/unlock state tracker.
 *
 * Simplified: all persistent auth data moved to [SecurePreferencesManager].
 * This class only tracks the runtime lock state for the current app session.
 *
 * Starts UNLOCKED — AuthViewModel sets the correct lock state after loading
 * from [AuthRepository]. Starting LOCKED caused the BiometricLockScreen to
 * appear before we knew whether a PIN was ever set.
 */
@Singleton
class AppLockManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    sealed class LockState {
        data object Locked : LockState()
        data object Unlocked : LockState()
    }

    // Starts UNLOCKED — AuthViewModel sets real state after IO load
    private val _lockState = MutableStateFlow<LockState>(LockState.Unlocked)
    val lockState: StateFlow<LockState> = _lockState.asStateFlow()

    fun unlock() { _lockState.value = LockState.Unlocked }
    fun lock()   { _lockState.value = LockState.Locked   }

    /**
     * Checks if the device hardware supports biometric authentication
     * and if the user has enrolled fingerprints/face.
     */
    fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }
}
