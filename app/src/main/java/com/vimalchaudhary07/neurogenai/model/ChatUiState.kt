package com.vimalchaudhary07.neurogenai.model

data class ChatUiState(
    val activeSessionId: String? = null,
    val sessions: List<ChatSessionUi> = emptyList(),
    val messages: List<ChatMessageUi> = emptyList(),
    val inputText: String = "",
    val isGenerating: Boolean = false,
    val crisisDetected: Boolean = false,
    val errorMessage: String? = null,
)

data class ChatSessionUi(
    val id: String,
    val title: String,
    val updatedAtEpochMillis: Long,
)

data class ChatMessageUi(
    val id: String,
    val sessionId: String,
    val role: ChatMessageRoleUi,
    val content: String,
    val createdAtEpochMillis: Long,
    val isCrisisFlagged: Boolean = false,
)

enum class ChatMessageRoleUi { USER, ASSISTANT, SYSTEM }
