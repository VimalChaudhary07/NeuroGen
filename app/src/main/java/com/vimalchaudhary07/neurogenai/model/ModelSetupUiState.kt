package com.vimalchaudhary07.neurogenai.model

import com.vimalchaudhary07.neurogenai.llm.LlmModel

data class DeviceProfileUi(
    val totalRamMb: Int,
    val availableRamMb: Int,
    val cpuCoreCount: Int,
    val freeStorageMb: Int,
    val hardwareName: String,
    val isHighEndChip: Boolean,
)

data class ModelSelectionUi(
    val model: LlmModel,
    val isRecommended: Boolean,
    val canRunOnDevice: Boolean,
    val hasEnoughStorage: Boolean,
    val warningMessage: String?,
)

data class ModelSetupUiState(
    val deviceProfile: DeviceProfileUi? = null,
    val modelSelections: List<ModelSelectionUi> = emptyList(),
    val selectedModelId: String? = null,
    val downloadState: DownloadStateUi = DownloadStateUi.Idle,
    val activeModelId: String? = null,
    val downloadedModelIds: List<String> = emptyList(),
)

sealed class DownloadStateUi {
    data object Idle : DownloadStateUi()
    data class Downloading(val percent: Int, val downloadedMb: Float, val totalMb: Float) : DownloadStateUi()
    data object Verifying : DownloadStateUi()
    data object Complete : DownloadStateUi()
    data class Failed(val reason: String) : DownloadStateUi()
}
