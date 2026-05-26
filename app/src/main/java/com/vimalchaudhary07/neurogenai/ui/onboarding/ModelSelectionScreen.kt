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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.llm.LlmModel
import com.vimalchaudhary07.neurogenai.model.*
import com.vimalchaudhary07.neurogenai.ui.theme.GoldBadge
import com.vimalchaudhary07.neurogenai.ui.theme.NeutralGray

@Composable
fun ModelSelectionScreen(
    viewModel: IModelSetupViewModel,
    onSetupComplete: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    LaunchedEffect(Unit) {
        viewModel.loadDeviceProfile()
    }
    
    // Sort models: recommended first, then by quality rating descending
    val sortedModels = remember(uiState.modelSelections) {
        uiState.modelSelections.sortedWith(
            compareByDescending<ModelSelectionUi> { it.isRecommended }
                .thenByDescending { it.model.qualityRating }
        )
    }

    // Recommended is expanded by default, others collapsed
    val recommendedModelId = remember(uiState.modelSelections) {
        uiState.modelSelections.firstOrNull { it.isRecommended }?.model?.id
    }
    var expandedModelId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(recommendedModelId) {
        if (expandedModelId == null && recommendedModelId != null) {
            expandedModelId = recommendedModelId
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
                .padding(horizontal = 24.dp)
                .safeDrawingPadding()
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Headers
            Text(
                text = "Choose Your AI Brain",
                fontSize = 24.sp,
                fontFamily = MaterialTheme.typography.headlineMedium.fontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = "NeuroGen detected your device",
                fontSize = 14.sp,
                fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                color = NeutralGray
            )

            // Device profile card
            uiState.deviceProfile?.let { device ->
                val ramDisplay = "${device.totalRamMb / 1024} GB RAM"
                val storageDisplay = "%.1f GB free".format(device.freeStorageMb / 1024f)
                val chipLine = device.hardwareName.takeIf { it.isNotBlank() && it != "Unknown" }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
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
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "📱 ${device.tierLabel} Device",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = buildString {
                                    append(ramDisplay)
                                    append(" · ")
                                    append(storageDisplay)
                                    if (chipLine != null) {
                                        append(" · ")
                                        append(chipLine)
                                    }
                                },
                                fontSize = 13.sp,
                                color = NeutralGray
                            )
                        }
                    }
                }
            }

            // Expandable catalogue list
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // recommended model card
                val recommendedItem = sortedModels.firstOrNull { it.isRecommended }
                if (recommendedItem != null) {
                    item {
                        Column {
                            // Gold divider
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = GoldBadge.copy(alpha = 0.5f))
                                Text(
                                    text = " ⭐ RECOMMENDED ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBadge,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f), color = GoldBadge.copy(alpha = 0.5f))
                            }
                            
                            ModelCard(
                                selection = recommendedItem,
                                isExpanded = expandedModelId == recommendedItem.model.id,
                                isSelected = uiState.selectedModelId == recommendedItem.model.id,
                                isDownloaded = uiState.downloadedModelIds.contains(recommendedItem.model.id),
                                downloadState = if (uiState.selectedModelId == recommendedItem.model.id) uiState.downloadState else DownloadStateUi.Idle,
                                onCardTapped = {
                                    expandedModelId = if (expandedModelId == recommendedItem.model.id) null else recommendedItem.model.id
                                    viewModel.selectModel(recommendedItem.model.id)
                                },
                                onDownloadTapped = {
                                    viewModel.selectModel(recommendedItem.model.id)
                                    viewModel.startDownload()
                                },
                                onCancelTapped = {
                                    viewModel.cancelDownload()
                                }
                            )
                        }
                    }
                }

                // All models divider
                val otherModels = sortedModels.filter { !it.isRecommended }
                if (otherModels.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
                            Text(
                                text = " All Models ",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeutralGray,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
                        }
                    }

                    items(otherModels, key = { it.model.id }) { selection ->
                        ModelCard(
                            selection = selection,
                            isExpanded = expandedModelId == selection.model.id,
                            isSelected = uiState.selectedModelId == selection.model.id,
                            isDownloaded = uiState.downloadedModelIds.contains(selection.model.id),
                            downloadState = if (uiState.selectedModelId == selection.model.id) uiState.downloadState else DownloadStateUi.Idle,
                            onCardTapped = {
                                expandedModelId = if (expandedModelId == selection.model.id) null else selection.model.id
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
            }

            // Start NeuroGen Button shown when download completes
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
fun ModelCard(
    selection: ModelSelectionUi,
    isExpanded: Boolean,
    isSelected: Boolean,
    isDownloaded: Boolean,
    downloadState: DownloadStateUi,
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
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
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
                    Text(
                        text = model.displayName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = model.developer,
                        fontSize = 12.sp,
                        color = NeutralGray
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
                        tint = NeutralGray
                    )
                }
            }

            // Compact download chip — always visible even when card is collapsed
            if (!isDownloaded) {
                when (downloadState) {
                    is DownloadStateUi.Idle -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "%.1f GB · %s RAM".format(
                                    model.diskSizeMb / 1024f,
                                    "%.1f".format(model.ramRequiredMb / 1024f)
                                ),
                                fontSize = 12.sp,
                                color = NeutralGray
                            )
                            FilledTonalButton(
                                onClick = onDownloadTapped,
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "%.1f GB".format(model.diskSizeMb / 1024f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    is DownloadStateUi.Downloading -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { downloadState.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )
                        Text(
                            text = "${downloadState.percent}% · ${downloadState.downloadedMb.toInt()} / ${downloadState.totalMb.toInt()} MB",
                            fontSize = 11.sp,
                            color = NeutralGray,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    is DownloadStateUi.Failed -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Download failed — tap to retry",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            FilledTonalButton(
                                onClick = onDownloadTapped,
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Retry",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    is DownloadStateUi.Verifying -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Verifying…", fontSize = 12.sp, color = NeutralGray)
                        }
                    }
                    is DownloadStateUi.Complete -> { /* handled by isDownloaded flag */ }
                }
            }

            // Expanded Details Block
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // Model stats specs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SpecStat(label = "Params", value = model.parameterCount)
                        SpecStat(label = "Disk Size", value = "%.1f GB".format(model.diskSizeMb / 1024f))
                        SpecStat(label = "RAM Needed", value = "%.1f GB".format(model.ramRequiredMb / 1024f))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SpecStat(label = "Speed", value = model.tokensPerSecond)
                        SpecStat(
                            label = "Depth",
                            value = model.personalityScore,
                            highlightColor = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Recommendation reason
                    Text(
                        text = model.recommendationReason,
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        color = NeutralGray,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Warning card if RAM low or storage low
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
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = warning,
                                    fontSize = 12.sp,
                                    color = Color(0xFF805500),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action buttons or progress bars
                    if (isDownloaded) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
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
                                    text = "Ready!",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    } else {
                        when (downloadState) {
                            is DownloadStateUi.Idle, is DownloadStateUi.Failed -> {
                                // Show prominent error card when download failed
                                if (downloadState is DownloadStateUi.Failed) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Download failed: ${downloadState.reason}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = onDownloadTapped,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Download %.1f GB".format(model.diskSizeMb / 1024f))
                                }
                            }
                            is DownloadStateUi.Downloading -> {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Downloading... ${downloadState.downloadedMb.toInt()} MB / ${downloadState.totalMb.toInt()} MB (${downloadState.percent}%)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { downloadState.percent / 100f },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = onCancelTapped,
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(text = "Cancel")
                                    }
                                }
                            }
                            is DownloadStateUi.Verifying -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(text = "Verifying download...", fontSize = 13.sp)
                                }
                            }
                            is DownloadStateUi.Complete -> {
                                Text(
                                    text = "Verified successfully!",
                                    fontSize = 13.sp,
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
fun SpecStat(label: String, value: String, highlightColor: Color? = null) {
    Column {
        Text(text = label, fontSize = 11.sp, color = NeutralGray)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = highlightColor ?: MaterialTheme.colorScheme.onBackground
        )
    }
}
