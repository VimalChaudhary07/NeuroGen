package com.vimalchaudhary07.neurogenai.model

data class VoiceUiState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val amplitude: Float = 0f,
)
