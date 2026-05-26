package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.WearableBrand
import com.vimalchaudhary07.neurogenai.model.WearableUiState
import kotlinx.coroutines.flow.StateFlow

interface IWearableViewModel {
    val uiState: StateFlow<WearableUiState>
    fun checkAvailability()
    fun connectBrand(brand: WearableBrand)
    fun disconnect()
    fun refreshData()
}
