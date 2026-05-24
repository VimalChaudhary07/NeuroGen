package com.vimalchaudhary07.neurogenai.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vimalchaudhary07.neurogenai.R
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.ui.theme.NeutralGray

@Composable
fun SetupProfileScreen(
    onProfileSetupComplete: (name: String, tone: String) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf("Balanced") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Spacer(modifier = Modifier.height(20.dp))

                // Title
                Text(
                    text = stringResource(id = R.string.setup_title),
                    fontSize = 24.sp,
                    fontFamily = MaterialTheme.typography.headlineMedium.fontFamily,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Subtitle
                Text(
                    text = "NeuroGen is built for you alone",
                    fontSize = 14.sp,
                    fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                    color = NeutralGray,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(36.dp))

                // Name section label
                Text(
                    text = "What is your name?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Outlined Name Text Field
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    placeholder = { Text(stringResource(id = R.string.setup_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Tone selection label
                Text(
                    text = stringResource(id = R.string.setup_tone_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 3 Tone Selector Chips (single-select)
                val tones = listOf(
                    "Warm" to stringResource(id = R.string.tone_warm),
                    "Balanced" to stringResource(id = R.string.tone_balanced),
                    "Professional" to stringResource(id = R.string.tone_professional)
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tones.forEach { (key, label) ->
                        val isSelected = selectedTone == key
                        val containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        val borderColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTone = key },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, borderColor),
                            colors = CardDefaults.cardColors(containerColor = containerColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedTone = key },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }

            // Save Button
            Button(
                onClick = {
                    if (displayName.isNotBlank()) {
                        onProfileSetupComplete(displayName, selectedTone)
                    }
                },
                enabled = displayName.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                )
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (displayName.isNotBlank()) Color.White else Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SetupProfileScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        SetupProfileScreen(onProfileSetupComplete = { _, _ -> })
    }
}

@Preview(showBackground = true)
@Composable
fun SetupProfileScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        SetupProfileScreen(onProfileSetupComplete = { _, _ -> })
    }
}
