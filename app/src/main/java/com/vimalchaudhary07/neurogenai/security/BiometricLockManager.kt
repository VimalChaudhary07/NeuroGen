package com.vimalchaudhary07.neurogenai.security

import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

private const val TAG = "BiometricLockManager"

/**
 * Handles biometric prompt display and result callbacks.
 *
 * FIXED: Uses BIOMETRIC_STRONG only (not DEVICE_CREDENTIAL).
 * Using DEVICE_CREDENTIAL with setNegativeButtonText causes a crash.
 * Using DEVICE_CREDENTIAL alone shows system PIN/pattern instead of fingerprint.
 *
 * We only want fingerprint/face — the PIN fallback is our own custom PIN screen.
 */
@Singleton
class BiometricLockManager @Inject constructor() {

    /**
     * Checks if biometric authentication is available on this device.
     * Uses Application context-safe approach (no Activity needed).
     */
    fun canAuthenticate(activity: FragmentActivity): BiometricLockStatus {
        return when (BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS          -> BiometricLockStatus.Available
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricLockStatus.NotEnrolled
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE   -> BiometricLockStatus.NoHardware
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricLockStatus.HardwareUnavailable
            else                                        -> BiometricLockStatus.Unavailable
        }
    }

    /**
     * Shows the biometric prompt and suspends until a result is received.
     *
     * Returns [BiometricAuthResult.Success] on success.
     * Returns [BiometricAuthResult.Error] with code+message on failure/cancel.
     * Returns [BiometricAuthResult.UserCancelled] when user dismisses or presses "Use PIN".
     */
    suspend fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock NeuroGen",
        subtitle: String = "Use fingerprint to access your private space",
        negativeButtonText: String = "Use PIN Instead",
    ): BiometricAuthResult = suspendCancellableCoroutine { continuation ->
        val completed = AtomicBoolean(false)

        fun complete(result: BiometricAuthResult) {
            if (completed.compareAndSet(false, true)) {
                continuation.resume(result)
            }
        }

        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    Log.d(TAG, "Biometric authentication succeeded")
                    complete(BiometricAuthResult.Success)
                }

                override fun onAuthenticationFailed() {
                    // A single attempt failed — user can retry, don't complete yet
                    Log.d(TAG, "Biometric attempt failed (user can retry)")
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    Log.d(TAG, "Biometric error: code=$errorCode msg=$errString")
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED -> complete(BiometricAuthResult.UserCancelled)
                        else -> complete(BiometricAuthResult.Error(errorCode, errString.toString()))
                    }
                }
            },
        )

        continuation.invokeOnCancellation {
            completed.set(true)
            prompt.cancelAuthentication()
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            // MUST use setNegativeButtonText when NOT using DEVICE_CREDENTIAL
            // This was missing before — caused IllegalArgumentException on some devices
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()

        prompt.authenticate(promptInfo)
    }

    private companion object {
        // BIOMETRIC_STRONG only — no DEVICE_CREDENTIAL
        // DEVICE_CREDENTIAL would show system PIN/pattern instead of fingerprint
        // and conflicts with setNegativeButtonText (they're mutually exclusive)
        const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG
    }
}

sealed interface BiometricLockStatus {
    data object Available           : BiometricLockStatus
    data object NotEnrolled         : BiometricLockStatus
    data object NoHardware          : BiometricLockStatus
    data object HardwareUnavailable : BiometricLockStatus
    data object Unavailable         : BiometricLockStatus
}

sealed interface BiometricAuthResult {
    data object Success       : BiometricAuthResult
    data object UserCancelled : BiometricAuthResult
    data class Error(val code: Int, val message: String) : BiometricAuthResult
}
