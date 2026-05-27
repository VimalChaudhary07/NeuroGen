package com.vimalchaudhary07.neurogenai.ui.onboarding

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vimalchaudhary07.neurogenai.ui.theme.CrisisRed
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.ui.theme.NeutralGray
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SecuritySetupScreen(
    onSecuritySetupComplete: (pin: String?, useBiometric: Boolean) -> Unit
) {
    var isConfirmStep by remember { mutableStateOf(false) }
    var pinFirstEntry by remember { mutableStateOf("") }
    var pinConfirmEntry by remember { mutableStateOf("") }
    var useBiometric by remember { mutableStateOf(false) } // opt-in, not opt-out
    var showWarning by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    
    // Shake animation setup
    val shakeOffset = remember { Animatable(0f) }
    val shakeModifier = Modifier.offset(x = shakeOffset.value.dp)

    fun performShake() {
        coroutineScope.launch {
            pinError = true
            repeat(3) {
                shakeOffset.animateTo(10f, animationSpec = tween(50, easing = LinearEasing))
                shakeOffset.animateTo(-10f, animationSpec = tween(50, easing = LinearEasing))
            }
            shakeOffset.animateTo(0f)
            delay(1000)
            pinError = false
        }
    }

    val currentPinLength = if (isConfirmStep) pinConfirmEntry.length else pinFirstEntry.length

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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(20.dp))

                // Title
                Text(
                    text = "Protect Your Space",
                    fontSize = 24.sp,
                    fontFamily = MaterialTheme.typography.headlineMedium.fontFamily,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Subtitle
                Text(
                    text = "NeuroGen locks automatically when you leave",
                    fontSize = 14.sp,
                    fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                    color = NeutralGray,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Label for step
                Text(
                    text = if (isConfirmStep) "Confirm your 4-digit PIN" else "Create a 4-digit PIN",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (pinError) CrisisRed else MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(16.dp))

                // PIN Circles representing digits entered
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = shakeModifier
                ) {
                    repeat(4) { index ->
                        val active = index < currentPinLength
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        if (pinError) CrisisRed else MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
                                    }
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Biometrics Option Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Use Fingerprint / Face",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Also unlock with biometric secure ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeutralGray
                                )
                            }
                        }
                        Switch(
                            checked = useBiometric,
                            onCheckedChange = { useBiometric = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                // Skipped Warning Card
                if (showWarning) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0F0)),
                        border = BorderStroke(1.dp, CrisisRed.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = CrisisRed,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Warning: Anyone can open the app and access your encrypted logs without security if you skip setup.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrisisRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // PIN Numpad overlay
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val numpadDigits = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("Clear", "0", "Back")
                )

                numpadDigits.forEach { row ->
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
                                        if (pinError) return@clickable
                                        when (digit) {
                                            "Clear" -> {
                                                if (isConfirmStep) pinConfirmEntry = "" else pinFirstEntry = ""
                                            }
                                            "Back" -> {
                                                if (isConfirmStep) {
                                                    if (pinConfirmEntry.isNotEmpty()) pinConfirmEntry = pinConfirmEntry.dropLast(1)
                                                } else {
                                                    if (pinFirstEntry.isNotEmpty()) pinFirstEntry = pinFirstEntry.dropLast(1)
                                                }
                                            }
                                            else -> {
                                                if (isConfirmStep) {
                                                    if (pinConfirmEntry.length < 4) {
                                                        pinConfirmEntry += digit
                                                        if (pinConfirmEntry.length == 4) {
                                                            // Verify PIN matching
                                                            if (pinConfirmEntry == pinFirstEntry) {
                                                                onSecuritySetupComplete(pinFirstEntry, useBiometric)
                                                            } else {
                                                                performShake()
                                                                pinConfirmEntry = ""
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    if (pinFirstEntry.length < 4) {
                                                        pinFirstEntry += digit
                                                        if (pinFirstEntry.length == 4) {
                                                            isConfirmStep = true
                                                        }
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

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom skip options
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = {
                        if (!showWarning) {
                            showWarning = true
                        } else {
                            onSecuritySetupComplete(null, false)
                        }
                    }) {
                        Text(
                            text = if (showWarning) "Understand, Skip Security" else "Skip for now",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showWarning) CrisisRed else NeutralGray
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SecuritySetupScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        SecuritySetupScreen(onSecuritySetupComplete = { _, _ -> })
    }
}

@Preview(showBackground = true)
@Composable
fun SecuritySetupScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        SecuritySetupScreen(onSecuritySetupComplete = { _, _ -> })
    }
}
