package com.vimalchaudhary07.neurogenai.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

@Singleton
class BiometricLockManager @Inject constructor() {
    fun canAuthenticate(activity: FragmentActivity): BiometricLockStatus {
        return when (
            BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS)
        ) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricLockStatus.Available
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricLockStatus.NotEnrolled
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricLockStatus.NoHardware
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricLockStatus.HardwareUnavailable
            else -> BiometricLockStatus.Unavailable
        }
    }

    suspend fun authenticate(activity: FragmentActivity): BiometricAuthResult =
        suspendCancellableCoroutine { continuation ->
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
                        complete(BiometricAuthResult.Success)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        complete(BiometricAuthResult.Error(errorCode, errString.toString()))
                    }
                },
            )
            continuation.invokeOnCancellation {
                completed.set(true)
                prompt.cancelAuthentication()
            }
            prompt.authenticate(promptInfo())
        }

    private fun promptInfo(): BiometricPrompt.PromptInfo =
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock NeuroGen")
            .setSubtitle("Authenticate to access your private journal and chats")
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()

    private companion object {
        const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }
}

sealed interface BiometricLockStatus {
    data object Available : BiometricLockStatus
    data object NotEnrolled : BiometricLockStatus
    data object NoHardware : BiometricLockStatus
    data object HardwareUnavailable : BiometricLockStatus
    data object Unavailable : BiometricLockStatus
}

sealed interface BiometricAuthResult {
    data object Success : BiometricAuthResult
    data class Error(val code: Int, val message: String) : BiometricAuthResult
}
