package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.ModelSetupUiState
import kotlinx.coroutines.flow.StateFlow

interface IModelSetupViewModel {
    val uiState: StateFlow<ModelSetupUiState>
    fun loadDeviceProfile()
    fun selectModel(modelId: String)
    fun startDownload()
    fun cancelDownload()
    fun deleteModel(modelId: String)
}
