package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IWearableViewModel
import com.vimalchaudhary07.neurogenai.model.WearableBrand
import com.vimalchaudhary07.neurogenai.model.WearableUiState
import com.vimalchaudhary07.neurogenai.wearable.WearableRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class WearableViewModel @Inject constructor(
    private val wearableRepository: WearableRepository,
) : ViewModel(), IWearableViewModel {

    private val _uiState = MutableStateFlow(WearableUiState())
    override val uiState: StateFlow<WearableUiState> = _uiState.asStateFlow()

    init {
        checkAvailability()
    }

    override fun checkAvailability() {
        val available = wearableRepository.isAvailable()
        _uiState.value = _uiState.value.copy(isAvailable = available)
    }

    override fun connectBrand(brand: WearableBrand) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isConnecting = true,
                errorMessage = null,
                connectedBrand = brand,
            )
            refreshData()
            _uiState.value = _uiState.value.copy(
                isConnecting = false,
                hasPermission = true,
            )
        }
    }

    override fun disconnect() {
        _uiState.value = WearableUiState(isAvailable = _uiState.value.isAvailable)
    }

    override fun refreshData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                wearableRepository.observeWearableData().collect { snapshot ->
                    _uiState.value = _uiState.value.copy(
                        heartRateBpm = snapshot.heartRateBpm,
                        stepCount = snapshot.stepCount,
                        spO2Percent = snapshot.spO2Percent,
                        sleepHours = snapshot.sleepHours,
                        stressScore = snapshot.stressScore,
                        isLoading = false,
                        lastSyncTime = System.currentTimeMillis(),
                        hasPermission = snapshot.isConnected || _uiState.value.connectedBrand != null,
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message,
                )
            }
        }
    }
}
