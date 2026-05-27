package com.vimalchaudhary07.neurogenai.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.llm.MODEL_CATALOGUE
import com.vimalchaudhary07.neurogenai.llm.MediaPipeLlmEngine
import com.vimalchaudhary07.neurogenai.llm.ModelDownloadManager
import com.vimalchaudhary07.neurogenai.llm.ModelRecommendationEngine
import com.vimalchaudhary07.neurogenai.model.ModelDownloadState
import com.vimalchaudhary07.neurogenai.model.ModelSetupUiState
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "ModelSetupViewModel"

@HiltViewModel
class ModelSetupViewModel @Inject constructor(
    private val recommendationEngine: ModelRecommendationEngine,
    private val modelDownloadManager: ModelDownloadManager,
    private val llmEngine: MediaPipeLlmEngine,
    private val userProfileRepository: UserProfileRepository,
) : ViewModel(), IModelSetupViewModel {

    private val _uiState = MutableStateFlow(ModelSetupUiState())
    override val uiState: StateFlow<ModelSetupUiState> = _uiState.asStateFlow()

    /** Per-model download jobs — keyed by modelId. */
    private val downloadJobs = mutableMapOf<String, Job>()

    init {
        // Load device profile + already-downloaded model list on startup
        viewModelScope.launch { loadDeviceProfileInternal() }

        // Mirror the download manager's state map into our UI state
        viewModelScope.launch {
            modelDownloadManager.downloadStates.collect { statesMap ->
                _uiState.update { current ->
                    // When a model completes, add it to downloadedModelIds
                    val newlyCompleted = statesMap
                        .filter { (_, state) -> state is ModelDownloadState.Completed }
                        .map { (id, _) -> id }
                        .toSet()

                    current.copy(
                        downloadStates = statesMap,
                        downloadedModelIds = current.downloadedModelIds + newlyCompleted,
                        // If newly completed, set as active if none active
                        activeModelId = if (newlyCompleted.isNotEmpty() && current.activeModelId == null)
                            newlyCompleted.first()
                        else
                            current.activeModelId,
                        totalStorageUsedMb = modelDownloadManager.totalStorageUsedMb(),
                    )
                }

                // When download completes, persist active model + init engine
                statesMap.forEach { (modelId, state) ->
                    if (state is ModelDownloadState.Completed) {
                        Log.d(TAG, "MODEL_DEBUG: downloadCompleted | modelId=$modelId")
                        viewModelScope.launch(Dispatchers.IO) {
                            try {
                                llmEngine.initialize(modelId)
                                userProfileRepository.setActiveModel(modelId)
                                Log.d(TAG, "MODEL_DEBUG: activeModel=$modelId")
                            } catch (e: Exception) {
                                Log.e(TAG, "MODEL_DEBUG: Failed to init LLM engine for $modelId: ${e.message}")
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Device profile ────────────────────────────────────────────────────────

    override fun loadDeviceProfile() {
        viewModelScope.launch { loadDeviceProfileInternal() }
    }

    private suspend fun loadDeviceProfileInternal() = withContext(Dispatchers.IO) {
        val deviceProfile = recommendationEngine.getDeviceProfile()
        val selections = recommendationEngine.buildModelSelections(deviceProfile).map { selection ->
            selection.copy(isDownloaded = modelDownloadManager.isModelDownloaded(selection.model))
        }

        // Load persisted active model from profile
        val activeModelId = try {
            userProfileRepository.getOrCreateProfile()?.activeModelId?.takeIf { it.isNotBlank() }
        } catch (e: Exception) { null }

        // All model IDs that have a physical file on disk
        val downloadedIds = selections
            .filter { it.isDownloaded }
            .map { it.id }
            .toSet()

        _uiState.update { current ->
            current.copy(
                deviceProfile = deviceProfile,
                modelSelections = selections,
                selectedModelId = selections.firstOrNull { it.isRecommended }?.id,
                activeModelId = activeModelId,
                downloadedModelIds = downloadedIds,
                isLoading = false,
                totalStorageUsedMb = modelDownloadManager.totalStorageUsedMb(),
            )
        }

        Log.d(TAG, "MODEL_DEBUG: deviceProfile loaded | downloadedModels=$downloadedIds | activeModel=$activeModelId")
    }

    // ── Model selection ───────────────────────────────────────────────────────

    override fun selectModel(modelId: String) {
        _uiState.update { it.copy(selectedModelId = modelId) }
        Log.d(TAG, "MODEL_DEBUG: selectedModel=$modelId")
    }

    // ── Download ──────────────────────────────────────────────────────────────

    /**
     * Starts a download for [modelId] (or the current selectedModelId if null).
     * Only one download per model at a time. Does not limit concurrent downloads
     * across different models (per requirements).
     */
    override fun startDownload(modelId: String?) {
        val targetId = modelId ?: _uiState.value.selectedModelId ?: return
        val model = MODEL_CATALOGUE.firstOrNull { it.id == targetId } ?: return

        // Don't start if already downloading this specific model
        val currentState = _uiState.value.downloadStateFor(targetId)
        if (currentState is ModelDownloadState.Downloading) {
            Log.w(TAG, "MODEL_DEBUG: Already downloading $targetId — ignoring duplicate request")
            return
        }

        // Don't re-download if already complete
        if (currentState is ModelDownloadState.Completed || modelDownloadManager.isModelDownloaded(model)) {
            Log.d(TAG, "MODEL_DEBUG: $targetId already downloaded — skipping")
            return
        }

        // Cancel any existing job for this model (e.g. retry after failure)
        downloadJobs[targetId]?.cancel()

        Log.d(TAG, "MODEL_DEBUG: downloadStarted | modelId=$targetId")

        downloadJobs[targetId] = viewModelScope.launch {
            try {
                modelDownloadManager.downloadModel(model)
            } catch (e: CancellationException) {
                // Swallow — download manager already set state to Cancelled
                Log.d(TAG, "MODEL_DEBUG: downloadCancelled (job cancelled) | modelId=$targetId")
            } catch (e: Exception) {
                Log.e(TAG, "MODEL_DEBUG: download error | modelId=$targetId | ${e.message}")
            } finally {
                downloadJobs.remove(targetId)
            }
        }
    }

    /**
     * Cancels download for [modelId] (or current selectedModelId if null).
     * Stops: coroutine job + OkHttp TCP call + removes partial file.
     */
    override fun cancelDownload(modelId: String?) {
        val targetId = modelId ?: _uiState.value.selectedModelId ?: return
        Log.d(TAG, "MODEL_DEBUG: cancelDownload requested | modelId=$targetId")

        // 1. Cancel the OkHttp call via ModelDownloadManager
        modelDownloadManager.cancelDownload(targetId)
        // 2. Cancel the coroutine (triggers CancellationException in downloadModel)
        downloadJobs.remove(targetId)?.cancel()
    }

    // ── Model management ──────────────────────────────────────────────────────

    override fun setActiveModel(modelId: String) {
        _uiState.update { it.copy(activeModelId = modelId) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                userProfileRepository.setActiveModel(modelId)
                llmEngine.initialize(modelId)
                Log.d(TAG, "MODEL_DEBUG: activeModel=$modelId")
            } catch (e: Exception) {
                Log.e(TAG, "MODEL_DEBUG: Failed to set active model $modelId: ${e.message}")
            }
        }
    }

    override fun deleteModel(modelId: String) {
        // Cancel any active download first
        cancelDownload(modelId)
        modelDownloadManager.deleteModel(modelId)
        _uiState.update { current ->
            current.copy(
                downloadedModelIds = current.downloadedModelIds - modelId,
                activeModelId = current.activeModelId.takeUnless { it == modelId },
                modelSelections = current.modelSelections.map { selection ->
                    if (selection.id == modelId) selection.copy(isDownloaded = false) else selection
                },
                totalStorageUsedMb = modelDownloadManager.totalStorageUsedMb(),
            )
        }
        Log.d(TAG, "MODEL_DEBUG: model deleted | modelId=$modelId")
    }

    override fun deleteAllModels() {
        // Cancel all active downloads
        downloadJobs.keys.toList().forEach { cancelDownload(it) }
        modelDownloadManager.deleteAllModels()
        _uiState.update { current ->
            current.copy(
                downloadedModelIds = emptySet(),
                activeModelId = null,
                downloadStates = emptyMap(),
                modelSelections = current.modelSelections.map { it.copy(isDownloaded = false) },
                totalStorageUsedMb = 0L,
            )
        }
        Log.d(TAG, "MODEL_DEBUG: ALL models deleted")
    }

    override fun refreshDownloadedModels() {
        viewModelScope.launch(Dispatchers.IO) {
            val updatedSelections = _uiState.value.modelSelections.map { selection ->
                selection.copy(isDownloaded = modelDownloadManager.isModelDownloaded(selection.model))
            }
            _uiState.update { current ->
                current.copy(
                    modelSelections = updatedSelections,
                    downloadedModelIds = updatedSelections.filter { it.isDownloaded }.map { it.id }.toSet(),
                    totalStorageUsedMb = modelDownloadManager.totalStorageUsedMb(),
                )
            }
        }
    }
}
