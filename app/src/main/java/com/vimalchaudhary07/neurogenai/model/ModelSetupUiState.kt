package com.vimalchaudhary07.neurogenai.model

import com.vimalchaudhary07.neurogenai.llm.LlmModel

data class DeviceProfileUi(
    val totalRamMb: Int,
    val availableRamMb: Int,
    val cpuCoreCount: Int,
    val freeStorageMb: Int,
    val hardwareName: String,
    val isHighEndChip: Boolean,
    val ramDisplay: String = "${totalRamMb / 1024} GB RAM",
    val tierLabel: String = when {
        totalRamMb >= 12000 -> "Flagship"
        totalRamMb >= 8000 -> "High-End"
        totalRamMb >= 6000 -> "Mid-Range"
        else -> "Entry-Level"
    },
    val freeStorageDisplay: String = "${freeStorageMb / 1024} GB free",
)

data class ModelSelectionUi(
    val model: LlmModel,
    val isRecommended: Boolean,
    val canRunOnDevice: Boolean,
    val hasEnoughStorage: Boolean,
    val warningMessage: String?,
    val id: String = model.id,
    val displayName: String = model.displayName,
    val developer: String = model.developer,
    val parameterCount: String = model.parameterCount,
    val diskSizeDisplay: String = "${model.diskSizeMb / 1000f}".take(3) + " GB",
    val ramRequiredDisplay: String = "${model.ramRequiredMb / 1024} GB RAM",
    val tokensPerSecond: String = model.tokensPerSecond,
    val qualityStars: Int = model.qualityRating,
    val personalityScore: String = model.personalityScore,
    val tier: String = model.tier.name,
    val isDownloaded: Boolean = false,
    val recommendationReason: String = model.recommendationReason,
)

data class ModelSetupUiState(
    val deviceProfile: DeviceProfileUi? = null,
    val modelSelections: List<ModelSelectionUi> = emptyList(),
    val selectedModelId: String? = null,
    val downloadState: DownloadStateUi = DownloadStateUi.Idle,
    val activeModelId: String? = null,
    val downloadedModelIds: List<String> = emptyList(),
    val isLoading: Boolean = false,
)

sealed class DownloadStateUi {
    data object Idle : DownloadStateUi()
    data class Downloading(val percent: Int, val downloadedMb: Float, val totalMb: Float) : DownloadStateUi()
    data object Verifying : DownloadStateUi()
    data object Complete : DownloadStateUi()
    data class Failed(val reason: String) : DownloadStateUi()
}
