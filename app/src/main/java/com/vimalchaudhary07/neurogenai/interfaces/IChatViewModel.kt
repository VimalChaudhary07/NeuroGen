package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.ChatUiState
import kotlinx.coroutines.flow.StateFlow

interface IChatViewModel {
    val uiState: StateFlow<ChatUiState>
    val chatUiState: StateFlow<ChatUiState>
        get() = uiState

    fun startNewSession()
    fun selectSession(sessionId: String)
    fun updateInput(text: String)
    fun sendMessage()
    fun sendMessage(text: String) {
        updateInput(text)
        sendMessage()
    }
    fun stopGeneration()
    fun startVoiceInput() = Unit
    fun stopVoiceInput() = Unit
    fun endSession() = Unit
    fun dismissCrisisAlert() = Unit
    fun requestBreathingBreak() = Unit
    fun saveMessageAsQuote(messageId: String) = Unit
}
