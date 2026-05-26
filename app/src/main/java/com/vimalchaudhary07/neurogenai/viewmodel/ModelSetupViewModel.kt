package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.llm.LlmInitializationException
import com.vimalchaudhary07.neurogenai.llm.MODEL_CATALOGUE
import com.vimalchaudhary07.neurogenai.llm.MediaPipeLlmEngine
import com.vimalchaudhary07.neurogenai.llm.ModelDownloadManager
import com.vimalchaudhary07.neurogenai.llm.ModelRecommendationEngine
import com.vimalchaudhary07.neurogenai.model.DownloadStateUi
import com.vimalchaudhary07.neurogenai.model.ModelSetupUiState
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ModelSetupViewModel @Inject constructor(
    private val recommendationEngine: ModelRecommendationEngine,
    private val modelDownloadManager: ModelDownloadManager,
    private val llmEngine: MediaPipeLlmEngine,
    private val userProfileRepository: UserProfileRepository,
) : ViewModel(), IModelSetupViewModel {
    private val _uiState = MutableStateFlow(ModelSetupUiState())
    override val uiState: StateFlow<ModelSetupUiState> = _uiState.asStateFlow()
    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            modelDownloadManager.downloadState.collect { downloadState ->
                _uiState.update { current ->
                    val selectedModelId = current.selectedModelId
                    current.copy(
                        downloadState = downloadState,
                        activeModelId = if (downloadState is DownloadStateUi.Complete) {
                            selectedModelId ?: current.activeModelId
                        } else {
                            current.activeModelId
                        },
                        downloadedModelIds = if (
                            downloadState is DownloadStateUi.Complete &&
                            selectedModelId != null &&
                            selectedModelId !in current.downloadedModelIds
                        ) {
                            current.downloadedModelIds + selectedModelId
                        } else {
                            current.downloadedModelIds
                        },
                    )
                }
            }
        }
    }

    override fun loadDeviceProfile() {
        val deviceProfile = recommendationEngine.getDeviceProfile()
        val selections = recommendationEngine.buildModelSelections(deviceProfile).map { selection ->
            selection.copy(isDownloaded = modelDownloadManager.isModelDownloaded(selection.id))
        }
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
        val selectedModelId = _uiState.value.selectedModelId ?: return
        val model = MODEL_CATALOGUE.firstOrNull { it.id == selectedModelId } ?: return
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            try {
                modelDownloadManager.downloadModel(model)
                if (modelDownloadManager.isModelDownloaded(selectedModelId)) {
                    llmEngine.initialize(selectedModelId)
                    userProfileRepository.setActiveModel(selectedModelId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: LlmInitializationException) {
                _uiState.value = _uiState.value.copy(
                    downloadState = DownloadStateUi.Failed(
                        e.cause?.message ?: "Downloaded model could not be initialized."
                    )
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    downloadState = DownloadStateUi.Failed(e.message ?: "Model download failed.")
                )
            }
        }
    }

    override fun cancelDownload() {
        downloadJob?.cancel()
        _uiState.value = _uiState.value.copy(downloadState = DownloadStateUi.Idle)
    }

    override fun deleteModel(modelId: String) {
        modelDownloadManager.deleteModel(modelId)
        _uiState.value = _uiState.value.copy(
            downloadedModelIds = _uiState.value.downloadedModelIds - modelId,
            activeModelId = _uiState.value.activeModelId.takeUnless { it == modelId },
            modelSelections = _uiState.value.modelSelections.map { selection ->
                if (selection.id == modelId) selection.copy(isDownloaded = false) else selection
            },
        )
    }
}
