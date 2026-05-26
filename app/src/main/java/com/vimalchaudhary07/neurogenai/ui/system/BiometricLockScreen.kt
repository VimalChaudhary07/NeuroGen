package com.vimalchaudhary07.neurogenai.ui.system

import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.*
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

@Composable
fun BiometricLockScreen(
    viewModel: IAuthViewModel,
    userName: String = "Vimal",
    onUnlocked: () -> Unit
) {
    val uiState by viewModel.authUiState.collectAsStateWithLifecycle()
    var pinCode by remember { mutableStateOf("") }
    // Show PIN pad by default when biometric is not available
    var showPinOverlay by remember { mutableStateOf(!uiState.biometricAvailable) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    // Shake animation setup
    val shakeOffset = remember { Animatable(0f) }
    val shakeModifier = Modifier.offset(x = shakeOffset.value.dp)

    // Trigger shake on PIN error
    LaunchedEffect(uiState.pinError) {
        if (uiState.pinError) {
            coroutineScope.launch {
                repeat(3) {
                    shakeOffset.animateTo(10f, animationSpec = tween(50, easing = LinearEasing))
                    shakeOffset.animateTo(-10f, animationSpec = tween(50, easing = LinearEasing))
                }
                shakeOffset.animateTo(0f)
            }
            pinCode = ""
        }
    }

    // Navigate away when unlocked
    LaunchedEffect(uiState.isLocked) {
        if (!uiState.isLocked) {
            onUnlocked()
        }
    }

    // Build the real BiometricPrompt — only once, keyed to the activity
    val biometricPrompt = remember(context) {
        val activity = context as? FragmentActivity ?: return@remember null
        BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(context),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.onBiometricResult(true)
                }

                override fun onAuthenticationFailed() {
                    // A single scan failed; user can retry — do nothing
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    when (errorCode) {
                        // User tapped "Use PIN" button or dismissed the dialog
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED -> showPinOverlay = true
                        // Lockout or other hardware error — fall back to PIN
                        else -> {
                            viewModel.onBiometricResult(false)
                            showPinOverlay = true
                        }
                    }
                }
            }
        )
    }

    val promptInfo = remember {
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock NeuroGen")
            .setSubtitle("This app belongs to $userName")
            .setNegativeButtonText("Use PIN instead")
            .build()
    }

    // Launch biometric prompt automatically when the screen appears
    LaunchedEffect(uiState.biometricAvailable) {
        if (uiState.biometricAvailable && biometricPrompt != null) {
            showPinOverlay = false
            biometricPrompt.authenticate(promptInfo)
        } else {
            showPinOverlay = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Brand & Welcome Headers
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.neurogen_logo),
                    contentDescription = "NeuroGen Logo",
                    modifier = Modifier.size(80.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Welcome back",
                    fontSize = 22.sp,
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = userName,
                    fontSize = 18.sp,
                    fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                    fontWeight = FontWeight.Medium,
                    color = NeutralGray,
                    textAlign = TextAlign.Center
                )
            }

            // Fingerprint / PIN section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                if (uiState.pinError) {
                    Text(
                        text = "Incorrect PIN",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CrisisRed,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                if (!showPinOverlay && uiState.biometricAvailable) {
                    IconButton(
                        onClick = {
                            biometricPrompt?.authenticate(promptInfo)
                        },
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "Unlock with biometric",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        text = "Touch to unlock",
                        fontSize = 14.sp,
                        color = NeutralGray
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    TextButton(onClick = { showPinOverlay = true }) {
                        Text(
                            text = "Enter PIN",
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    // PIN circles representing input
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = shakeModifier.padding(bottom = 32.dp)
                    ) {
                        repeat(4) { index ->
                            val active = index < pinCode.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) {
                                            if (uiState.pinError) CrisisRed else MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            // Numeric PIN pad — shown when overlay is active or biometric unavailable
            if (showPinOverlay || !uiState.biometricAvailable) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val padDigits = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("Clear", "0", "Back")
                    )

                    padDigits.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { digit ->
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (digit == "Clear" || digit == "Back") Color.Transparent
                                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                        )
                                        .clickable {
                                            when (digit) {
                                                "Clear" -> pinCode = ""
                                                "Back" -> if (pinCode.isNotEmpty()) pinCode = pinCode.dropLast(1)
                                                else -> {
                                                    if (pinCode.length < 4) {
                                                        pinCode += digit
                                                        if (pinCode.length == 4) {
                                                            viewModel.submitPin(pinCode)
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = digit,
                                        fontSize = if (digit.length > 1) 14.sp else 22.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (digit.length > 1) NeutralGray else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.biometricAvailable) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(onClick = {
                                showPinOverlay = false
                                biometricPrompt?.authenticate(promptInfo)
                            }) {
                                Text(
                                    text = "Use Biometric",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeutralGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Mock interface viewmodel for Preview compiler stability
private class MockAuthViewModel : IAuthViewModel {
    private val _uiState = MutableStateFlow(AuthUiState(
        isLocked = true,
        biometricAvailable = true,
        biometricEnrolled = true
    ))
    override val uiState: StateFlow<AuthUiState> = _uiState
    override fun checkBiometricStatus() {}
    override fun unlock() {
        _uiState.value = _uiState.value.copy(isLocked = false)
    }
    override fun lock() {}
    override fun submitPin(pin: String) {
        if (pin == "1234") unlock() else _uiState.value = _uiState.value.copy(pinError = true)
    }
}

@Preview(showBackground = true)
@Composable
fun BiometricLockScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        BiometricLockScreen(
            viewModel = MockAuthViewModel(),
            onUnlocked = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun BiometricLockScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        BiometricLockScreen(
            viewModel = MockAuthViewModel(),
            onUnlocked = {}
        )
    }
}
