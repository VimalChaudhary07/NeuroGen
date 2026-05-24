package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.llm.ModelRecommendationEngine
import com.vimalchaudhary07.neurogenai.model.DownloadStateUi
import com.vimalchaudhary07.neurogenai.model.ModelSetupUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class ModelSetupViewModel @Inject constructor(
    private val recommendationEngine: ModelRecommendationEngine,
) : ViewModel(), IModelSetupViewModel {
    private val _uiState = MutableStateFlow(ModelSetupUiState())
    override val uiState: StateFlow<ModelSetupUiState> = _uiState.asStateFlow()

    override fun loadDeviceProfile() {
        val deviceProfile = recommendationEngine.getDeviceProfile()
        val selections = recommendationEngine.buildModelSelections(deviceProfile)
        _uiState.value = _uiState.value.copy(
            deviceProfile = deviceProfile,
            modelSelections = selections,
            selectedModelId = selections.firstOrNull { it.isRecommended }?.id,
            isLoading = false,
        )
    }

    override fun selectModel(modelId: String) {
        _uiState.value = _uiState.value.copy(selectedModelId = modelId)
    }

    override fun startDownload() {
        _uiState.value = _uiState.value.copy(downloadState = DownloadStateUi.Failed("Model download manager is not wired yet."))
    }

    override fun cancelDownload() {
        _uiState.value = _uiState.value.copy(downloadState = DownloadStateUi.Idle)
    }

    override fun deleteModel(modelId: String) {
        _uiState.value = _uiState.value.copy(
            downloadedModelIds = _uiState.value.downloadedModelIds - modelId,
            activeModelId = _uiState.value.activeModelId.takeUnless { it == modelId },
        )
    }
}
