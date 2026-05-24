package com.vimalchaudhary07.neurogenai.ui.util

import com.vimalchaudhary07.neurogenai.interfaces.IMoodViewModel
import com.vimalchaudhary07.neurogenai.model.MoodUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class MockMoodViewModel : IMoodViewModel {
    private val _uiState = MutableStateFlow(
        MoodUiState(
            moodStreak = 7,
            weeklyInsight = "Your mood remains calm and balanced. NeuroGen noticed a slight heart rate decrease during breathing sessions, correlating with improved relaxation scores on Wednesday and Friday.",
            weeklyScores = listOf(7f, 6f, 8f, 5f, 9f, 8f, 7f),
            monthlyHeatmap = listOf(
                0, 5, 6, 8, 7, 0, 9,
                8, 0, 7, 6, 5, 8, 0,
                7, 8, 9, 6, 7, 5, 8,
                0, 8, 7, 6, 8, 9, 7,
                8, 7, 0, 0, 0, 0, 0
            )
        )
    )
    override val uiState: StateFlow<MoodUiState> = _uiState
    override val moodUiState: StateFlow<MoodUiState> = _uiState
    
    override fun loadMoodEntries() {}
    
    override fun logMood(score: Int, emotions: List<String>, note: String?) {
        val currentScores = _uiState.value.weeklyScores.toMutableList()
        if (currentScores.isNotEmpty()) {
            currentScores[currentScores.size - 1] = score.toFloat()
        }
        _uiState.value = _uiState.value.copy(
            weeklyScores = currentScores,
            moodStreak = _uiState.value.moodStreak + 1
        )
    }
    
    override fun deleteMoodEntry(entryId: String) {}
    override fun clearError() {}
}
