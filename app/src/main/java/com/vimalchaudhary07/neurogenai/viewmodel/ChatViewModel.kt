package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import com.vimalchaudhary07.neurogenai.domain.CrisisDetector
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.model.ChatMessageRoleUi
import com.vimalchaudhary07.neurogenai.model.ChatMessageUi
import com.vimalchaudhary07.neurogenai.model.ChatSessionUi
import com.vimalchaudhary07.neurogenai.model.ChatUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class ChatViewModel @Inject constructor() : ViewModel(), IChatViewModel {
    private val _uiState = MutableStateFlow(ChatUiState())
    override val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    override fun startNewSession() {
        val sessionId = UUID.randomUUID().toString()
        val session = ChatSessionUi(sessionId, "New Session", System.currentTimeMillis())
        _uiState.value = _uiState.value.copy(
            activeSessionId = sessionId,
            sessionId = sessionId,
            sessions = listOf(session) + _uiState.value.sessions,
            isSessionActive = true,
        )
    }

    override fun selectSession(sessionId: String) {
        _uiState.value = _uiState.value.copy(activeSessionId = sessionId, sessionId = sessionId, isSessionActive = true)
    }

    override fun updateInput(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text)
    }

    override fun sendMessage() {
        val sessionId = _uiState.value.activeSessionId ?: return
        val content = _uiState.value.inputText.trim()
        if (content.isEmpty()) return

        val crisisDetected = CrisisDetector.detect(content)
        val message = ChatMessageUi(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = ChatMessageRoleUi.USER,
            content = content,
            createdAtEpochMillis = System.currentTimeMillis(),
            isCrisisFlagged = crisisDetected,
        )
        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages + message,
            inputText = "",
            crisisDetected = crisisDetected,
            isGenerating = !crisisDetected,
            isStreaming = !crisisDetected,
        )
    }

    override fun stopGeneration() {
        _uiState.value = _uiState.value.copy(isGenerating = false, isStreaming = false)
    }

    override fun startVoiceInput() {
        _uiState.value = _uiState.value.copy(isVoiceListening = true)
    }

    override fun stopVoiceInput() {
        _uiState.value = _uiState.value.copy(isVoiceListening = false, waveformAmplitude = 0f)
    }

    override fun endSession() {
        _uiState.value = _uiState.value.copy(isSessionActive = false, isGenerating = false, isStreaming = false)
    }

    override fun dismissCrisisAlert() {
        _uiState.value = _uiState.value.copy(crisisDetected = false)
    }

    override fun requestBreathingBreak() {
        _uiState.value = _uiState.value.copy(breathingBreakAvailable = true)
    }

    override fun saveMessageAsQuote(messageId: String) {
        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages.map { message ->
                if (message.id == messageId) message.copy(isCrisisFlagged = message.isCrisisFlagged) else message
            },
        )
    }
}
