package com.vimalchaudhary07.neurogenai.ui.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class MoodUiState(
    val moodStreak: Int = 7,
    val weeklyInsight: String = "Your mood remains calm and balanced. NeuroGen noticed a slight heart rate decrease during breathing sessions, correlating with improved relaxation scores on Wednesday and Friday.",
    val weeklyScores: List<Float> = listOf(7f, 6f, 8f, 5f, 9f, 8f, 7f), // Mon-Sun mood scores
    val monthlyHeatmap: List<Int> = listOf(
        0, 5, 6, 8, 7, 0, 9,
        8, 0, 7, 6, 5, 8, 0,
        7, 8, 9, 6, 7, 5, 8,
        0, 8, 7, 6, 8, 9, 7,
        8, 7, 0, 0, 0, 0, 0
    ) // 35 grid elements representing days of the month (intensity 1-10, 0 = no entry)
)

interface IMoodViewModel {
    val moodUiState: StateFlow<MoodUiState>
    fun logMood(score: Int, emotions: List<String>, note: String)
}

class MockMoodViewModel : IMoodViewModel {
    private val _uiState = MutableStateFlow(MoodUiState())
    override val moodUiState: StateFlow<MoodUiState> = _uiState
    
    override fun logMood(score: Int, emotions: List<String>, note: String) {
        val currentScores = _uiState.value.weeklyScores.toMutableList()
        currentScores[currentScores.size - 1] = score.toFloat()
        _uiState.value = _uiState.value.copy(
            weeklyScores = currentScores,
            moodStreak = _uiState.value.moodStreak + 1
        )
    }
}
