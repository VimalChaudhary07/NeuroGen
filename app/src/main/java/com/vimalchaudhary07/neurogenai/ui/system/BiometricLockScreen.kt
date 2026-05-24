package com.vimalchaudhary07.neurogenai.ui.system

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.model.AuthUiState
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme

@Composable
fun BiometricLockScreen(
    viewModel: IAuthViewModel,
    onUnlocked: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pinCode by remember { mutableStateOf("") }
    
    // Automatically trigger biometric unlock when screen opens if available
    LaunchedEffect(uiState.biometricAvailable, uiState.biometricEnrolled) {
        viewModel.checkBiometricStatus()
        if (uiState.biometricAvailable && uiState.biometricEnrolled) {
            viewModel.unlock()
        }
    }

    // Monitor locked state and navigate away when unlocked
    LaunchedEffect(uiState.isLocked) {
        if (!uiState.isLocked) {
            onUnlocked()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Secure Space Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Your space is safe",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Verify your identity to enter NeuroGen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                )
            }

            // Authentication Interface
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                // PIN dots indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(bottom = 32.dp)
                ) {
                    repeat(4) { index ->
                        val active = index < pinCode.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary 
                                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
                                )
                        )
                    }
                }

                // Error or authentication message
                if (uiState.errorMessage != null) {
                    Text(
                        text = uiState.errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                } else if (uiState.isAuthenticating) {
                    Text(
                        text = "Authenticating secure storage...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                // Fingerprint scanner button
                if (uiState.biometricAvailable) {
                    IconButton(
                        onClick = { viewModel.unlock() },
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "Use fingerprint scanner",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Tap to scan fingerprint",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }
            }

            // Tactile Numerical PIN Pad
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val pinLayout = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("Clear", "0", "Back")
                )

                pinLayout.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { digit ->
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (digit == "Clear" || digit == "Back") Color.Transparent
                                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    )
                                    .clickable {
                                        when (digit) {
                                            "Clear" -> pinCode = ""
                                            "Back" -> if (pinCode.isNotEmpty()) pinCode = pinCode.dropLast(1)
                                            else -> {
                                                if (pinCode.length < 4) {
                                                    pinCode += digit
                                                    if (pinCode.length == 4) {
                                                        viewModel.unlock()
                                                    }
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = digit,
                                    fontSize = if (digit.length > 1) 14.sp else 24.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (digit.length > 1) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f) 
                                            else MaterialTheme.colorScheme.primary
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
