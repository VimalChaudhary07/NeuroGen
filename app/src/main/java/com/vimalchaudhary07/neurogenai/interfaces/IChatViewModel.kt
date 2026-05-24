package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.ChatUiState
import kotlinx.coroutines.flow.StateFlow

interface IChatViewModel {
    val uiState: StateFlow<ChatUiState>
    fun startNewSession()
    fun selectSession(sessionId: String)
    fun updateInput(text: String)
    fun sendMessage()
    fun stopGeneration()
}
