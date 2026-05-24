package com.vimalchaudhary07.neurogenai.ui.onboarding

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.llm.LlmModel
import com.vimalchaudhary07.neurogenai.model.*
import com.vimalchaudhary07.neurogenai.ui.theme.GoldBadge

@Composable
fun ModelSelectionScreen(
    viewModel: IModelSetupViewModel,
    onSetupComplete: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    // Sort models by quality rating descending, placing recommended first if same
    val sortedModels = remember(uiState.modelSelections) {
        uiState.modelSelections.sortedWith(
            compareByDescending<ModelSelectionUi> { it.model.qualityRating }
                .thenByDescending { it.isRecommended }
        )
    }

    // Keep track of which model is expanded by user
    // Expand the recommended one by default
    val defaultExpandedId = remember(uiState.modelSelections) {
        uiState.modelSelections.firstOrNull { it.isRecommended }?.model?.id
    }
    var expandedModelId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(defaultExpandedId) {
        if (expandedModelId == null && defaultExpandedId != null) {
            expandedModelId = defaultExpandedId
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
                .padding(horizontal = 20.dp)
                .safeDrawingPadding()
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Header Section
            Text(
                text = "Choose Your AI Model",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Text(
                text = "Pick the mind of your psychologist. Larger models have deeper empathy but require more RAM.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                modifier = Modifier.padding(vertical = 6.dp)
            )

            // Device profile card
            uiState.deviceProfile?.let { device ->
                DeviceProfileCard(device)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Models list
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(sortedModels, key = { it.model.id }) { selection ->
                    val isExpanded = expandedModelId == selection.model.id
                    val isSelected = uiState.selectedModelId == selection.model.id
                    
                    ModelCardItem(
                        selection = selection,
                        isExpanded = isExpanded,
                        isSelected = isSelected,
                        downloadState = if (isSelected) uiState.downloadState else DownloadStateUi.Idle,
                        isDownloaded = uiState.downloadedModelIds.contains(selection.model.id),
                        onCardTapped = {
                            expandedModelId = if (isExpanded) null else selection.model.id
                            viewModel.selectModel(selection.model.id)
                        },
                        onDownloadTapped = {
                            viewModel.selectModel(selection.model.id)
                            viewModel.startDownload()
                        },
                        onCancelTapped = {
                            viewModel.cancelDownload()
                        }
                    )
                }
            }

            // Bottom Complete Action Bar (if active model downloaded or selected downloaded)
            val isCurrentModelReady = remember(uiState.downloadedModelIds, uiState.selectedModelId) {
                uiState.selectedModelId != null && uiState.downloadedModelIds.contains(uiState.selectedModelId)
            }

            if (isCurrentModelReady || uiState.downloadState is DownloadStateUi.Complete) {
                Button(
                    onClick = onSetupComplete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = "Start NeuroGen →",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun DeviceProfileCard(device: DeviceProfileUi) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.DeveloperMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                Text(
                    text = "NeuroGen detected your device:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = "📱 ${device.hardwareName} · ${device.totalRamMb / 1024} GB RAM",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                Text(
                    text = "${if (device.isHighEndChip) "🏆 Flagship Device" else "⚡ Standard Device"} · ${(device.freeStorageMb / 1024f).toString().take(4)} GB free storage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                )
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ModelCardItem(
    selection: ModelSelectionUi,
    isExpanded: Boolean,
    isSelected: Boolean,
    downloadState: DownloadStateUi,
    isDownloaded: Boolean,
    onCardTapped: () -> Unit,
    onDownloadTapped: () -> Unit,
    onCancelTapped: () -> Unit
) {
    val model = selection.model
    val borderStroke = when {
        selection.isRecommended -> BorderStroke(2.dp, GoldBadge)
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardTapped() },
        shape = RoundedCornerShape(20.dp),
        border = borderStroke,
        colors = CardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onBackground,
            disabledContainerColor = MaterialTheme.colorScheme.surface,
            disabledContentColor = MaterialTheme.colorScheme.onBackground
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Card Title/Header Line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = model.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (selection.isRecommended) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = GoldBadge),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "⭐ RECOMMENDED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${model.developer} · ${model.parameterCount} parameters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Rating Stars
                    Row(modifier = Modifier.padding(end = 8.dp)) {
                        repeat(5) { index ->
                            Icon(
                                imageVector = if (index < model.qualityRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                tint = GoldBadge,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }
            }

            // Expanded Details Block (Animated height transitions)
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // Model stats grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ModelStat(label = "Download", value = "${model.diskSizeMb} MB")
                        ModelStat(label = "RAM Needed", value = "${model.ramRequiredMb / 1024f} GB")
                        ModelStat(label = "Speed", value = model.tokensPerSecond)
                        ModelStat(label = "Depth", value = model.personalityScore)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Description / Recommendation Reason
                    Text(
                        text = "Why this choice?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = model.recommendationReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    // Warning card if RAM low or cannot run
                    selection.warningMessage?.let { warning ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF6E5)),
                            border = BorderStroke(1.dp, Color(0xFFFFD580)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFE68A00),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = warning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF805500),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action Button or Download Progress inside the card
                    if (isDownloaded) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Ready to Use",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    } else {
                        when (downloadState) {
                            is DownloadStateUi.Idle, is DownloadStateUi.Failed -> {
                                if (downloadState is DownloadStateUi.Failed) {
                                    Text(
                                        text = "Download Failed: ${downloadState.reason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                                Button(
                                    onClick = onDownloadTapped,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Download Model (${model.diskSizeMb} MB)",
                                        color = Color.White
                                    )
                                }
                            }
                            is DownloadStateUi.Downloading -> {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Downloading... ${downloadState.percent}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${downloadState.downloadedMb.toString().take(5)}MB / ${downloadState.totalMb.toString().take(5)}MB",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = downloadState.percent / 100f,
                                        modifier = Modifier.fillMaxWidth(),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = onCancelTapped,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(text = "Cancel Download")
                                    }
                                }
                            }
                            is DownloadStateUi.Verifying -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Verifying package integrity...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            is DownloadStateUi.Complete -> {
                                // Handled dynamically outside, but show positive state inside
                                Text(
                                    text = "Download verified & ready!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModelStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
