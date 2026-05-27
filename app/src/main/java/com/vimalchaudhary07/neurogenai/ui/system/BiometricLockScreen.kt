package com.vimalchaudhary07.neurogenai.ui.system

import android.util.Log
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.R
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.model.AuthUiState
import com.vimalchaudhary07.neurogenai.ui.theme.CrisisRed
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.ui.theme.NeutralGray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val TAG = "BiometricLockScreen"

// ─────────────────────────────────────────────────────────────────────────────
//  Root screen — decides which mode to show based on biometricEnabled flag
//
//  CASE 1: biometricEnabled=true  → show fingerprint UI first, "Use PIN" button
//  CASE 2: biometricEnabled=false → show PIN pad directly
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun BiometricLockScreen(
    viewModel: IAuthViewModel,
    userName: String = "there",
    onUnlocked: () -> Unit,
) {
    val uiState by viewModel.authUiState.collectAsStateWithLifecycle()
    var showPinPad by remember { mutableStateOf(!uiState.biometricEnabled) }
    var pinCode by remember { mutableStateOf("") }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Shake animation for wrong PIN
    val shakeOffset = remember { Animatable(0f) }

    // ── Effects ───────────────────────────────────────────────────────────────

    // Navigate away once unlocked
    LaunchedEffect(uiState.isLocked) {
        if (!uiState.isLocked) onUnlocked()
    }

    // Shake + clear on PIN error
    LaunchedEffect(uiState.pinError) {
        if (uiState.pinError) {
            coroutineScope.launch {
                repeat(3) {
                    shakeOffset.animateTo(10f, tween(50, easing = LinearEasing))
                    shakeOffset.animateTo(-10f, tween(50, easing = LinearEasing))
                }
                shakeOffset.animateTo(0f)
            }
            pinCode = ""
        }
    }

    // ── Biometric Prompt (built once, reused) ─────────────────────────────────
    val biometricPrompt = remember(context) {
        val activity = context as? FragmentActivity ?: return@remember null
        BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(context),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    Log.d(TAG, "Biometric succeeded")
                    viewModel.onBiometricResult(true)
                }
                override fun onAuthenticationFailed() {
                    Log.d(TAG, "Biometric attempt failed — user can retry")
                    // Single attempt failed — do NOT switch to PIN yet, let user retry
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    Log.d(TAG, "Biometric error: $errorCode - $errString")
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED -> {
                            // User pressed "Use PIN Instead" or back
                            showPinPad = true
                        }
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> {
                            // Too many failures — force PIN
                            showPinPad = true
                        }
                        else -> {
                            // Hardware error — fall back to PIN
                            showPinPad = true
                        }
                    }
                }
            },
        )
    }

    val promptInfo = remember {
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock NeuroGen")
            .setSubtitle("This app belongs to $userName")
            // Must use setNegativeButtonText when NOT using DEVICE_CREDENTIAL
            .setNegativeButtonText("Use PIN Instead")
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
    }

    // Auto-launch biometric when screen first appears (if biometric enabled)
    LaunchedEffect(uiState.biometricEnabled) {
        if (uiState.biometricEnabled && biometricPrompt != null && !showPinPad) {
            Log.d(TAG, "Auto-launching biometric prompt")
            biometricPrompt.authenticate(promptInfo)
        } else if (!uiState.biometricEnabled) {
            showPinPad = true
        }
    }

    // ── UI ────────────────────────────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(16.dp))

            LockScreenHeader(userName = userName)

            AnimatedContent(
                targetState = showPinPad,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                label = "lock_mode_transition",
                modifier = Modifier.weight(1f),
            ) { inPinMode ->
                if (!inPinMode && uiState.biometricEnabled) {
                    // ── Biometric mode ────────────────────────────────────────
                    BiometricModeContent(
                        pinError = uiState.pinError,
                        onTapFingerprint = { biometricPrompt?.authenticate(promptInfo) },
                        onUsePinInstead = { showPinPad = true },
                    )
                } else {
                    // ── PIN mode ──────────────────────────────────────────────
                    PinModeContent(
                        pinError = uiState.pinError,
                        pinCode = pinCode,
                        shakeOffset = shakeOffset.value,
                    )
                }
            }

            // PIN numpad — shown in pin mode
            if (showPinPad) {
                Column {
                    NumericKeypad(
                        onDigit = { digit ->
                            if (pinCode.length < 4) {
                                pinCode += digit
                                if (pinCode.length == 4) viewModel.submitPin(pinCode)
                            }
                        },
                        onBack = { if (pinCode.isNotEmpty()) pinCode = pinCode.dropLast(1) },
                        onClear = { pinCode = "" },
                        showBiometricLink = uiState.biometricEnabled,
                        onSwitchToBiometric = {
                            showPinPad = false
                            pinCode = ""
                            biometricPrompt?.authenticate(promptInfo)
                        },
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// LockScreenHeader
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun LockScreenHeader(userName: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(id = R.drawable.neurogen_logo),
            contentDescription = "NeuroGen Logo",
            modifier = Modifier.size(80.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Welcome back",
            fontSize = 22.sp,
            fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = userName,
            fontSize = 18.sp,
            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
            fontWeight = FontWeight.Medium,
            color = NeutralGray,
            textAlign = TextAlign.Center,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// BiometricModeContent — fingerprint icon + "Use PIN Instead"
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun BiometricModeContent(
    pinError: Boolean,
    onTapFingerprint: () -> Unit,
    onUsePinInstead: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (pinError) {
            Text(
                text = "Authentication failed",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = CrisisRed,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }

        // Fingerprint tap button
        IconButton(
            onClick = onTapFingerprint,
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
        ) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = "Unlock with fingerprint",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(52.dp),
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("Touch to unlock", fontSize = 14.sp, color = NeutralGray)

        Spacer(Modifier.height(32.dp))

        // "Use PIN Instead" — clearly visible secondary action
        OutlinedButton(
            onClick = onUsePinInstead,
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(
                text = "Use PIN Instead",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PinModeContent — 4 dot indicators + optional error
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PinModeContent(
    pinError: Boolean,
    pinCode: String,
    shakeOffset: Float,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (pinError) {
            Text(
                text = "Incorrect PIN. Try again.",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = CrisisRed,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
        PinDots(pinCode = pinCode, pinError = pinError, shakeOffset = shakeOffset)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PinDots
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PinDots(pinCode: String, pinError: Boolean, shakeOffset: Float) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.offset(x = shakeOffset.dp),
    ) {
        repeat(4) { index ->
            val active = index < pinCode.length
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            active && pinError -> CrisisRed
                            active            -> MaterialTheme.colorScheme.primary
                            else              -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
                        },
                    ),
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// NumericKeypad
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NumericKeypad(
    onDigit: (String) -> Unit,
    onBack: () -> Unit,
    onClear: () -> Unit,
    showBiometricLink: Boolean,
    onSwitchToBiometric: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("Clear", "0", "Back"),
    )

    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { label ->
                    KeypadCell(label = label, onTap = {
                        when (label) {
                            "Clear" -> onClear()
                            "Back"  -> onBack()
                            else    -> onDigit(label)
                        }
                    })
                }
            }
        }

        if (showBiometricLink) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onSwitchToBiometric) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Use Fingerprint", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun KeypadCell(label: String, onTap: () -> Unit) {
    val isAction = label == "Clear" || label == "Back"
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(
                if (isAction) Color.Transparent
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            )
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = if (isAction) 14.sp else 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isAction) NeutralGray else MaterialTheme.colorScheme.primary,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Preview-only mock
// ─────────────────────────────────────────────────────────────────────────────
private class MockAuthViewModel : IAuthViewModel {
    private val _uiState = MutableStateFlow(
        AuthUiState(isStateLoaded = true, isLocked = true, biometricEnabled = true, biometricAvailable = true),
    )
    override val uiState: StateFlow<AuthUiState> = _uiState
    override fun unlock() { _uiState.value = _uiState.value.copy(isLocked = false) }
    override fun lock()   { _uiState.value = _uiState.value.copy(isLocked = true) }
    override fun submitPin(pin: String) {
        if (pin == "1234") unlock() else _uiState.value = _uiState.value.copy(pinError = true)
    }
}

@Preview(showBackground = true)
@Composable
fun BiometricLockScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        BiometricLockScreen(viewModel = MockAuthViewModel(), onUnlocked = {})
    }
}

@Preview(showBackground = true)
@Composable
fun BiometricLockScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        BiometricLockScreen(viewModel = MockAuthViewModel(), onUnlocked = {})
    }
}
