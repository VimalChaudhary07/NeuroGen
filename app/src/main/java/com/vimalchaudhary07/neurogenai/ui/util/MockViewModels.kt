package com.vimalchaudhary07.neurogenai.ui.util

import java.util.UUID
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.llm.MODEL_CATALOGUE
import com.vimalchaudhary07.neurogenai.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MockAuthViewModel : IAuthViewModel {
    private val _uiState = MutableStateFlow(AuthUiState(
        isLocked = true,
        biometricAvailable = true,
        biometricEnrolled = true
    ))
    override val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    override fun checkBiometricStatus() {}

    override fun unlock() {
        _uiState.value = _uiState.value.copy(
            isAuthenticating = true,
            errorMessage = null
        )
        // Simulate minor secure check delay
        val scope = CoroutineScope(Dispatchers.Main)
        scope.launch {
            delay(800)
            _uiState.value = _uiState.value.copy(
                isLocked = false,
                isAuthenticating = false
            )
        }
    }

    override fun lock() {
        _uiState.value = _uiState.value.copy(isLocked = true)
    }
}

class MockModelSetupViewModel : IModelSetupViewModel {
    private val _uiState = MutableStateFlow(ModelSetupUiState(
        deviceProfile = DeviceProfileUi(
            totalRamMb = 8192,
            availableRamMb = 4608,
            cpuCoreCount = 8,
            freeStorageMb = 46080,
            hardwareName = "Snapdragon 8 Gen 2",
            isHighEndChip = true
        ),
        modelSelections = MODEL_CATALOGUE.map { model ->
            ModelSelectionUi(
                model = model,
                isRecommended = model.id == "gemma3-4b",
                canRunOnDevice = model.ramRequiredMb <= 8000,
                hasEnoughStorage = true,
                warningMessage = if (model.id == "gemma3-9b") "Needs 12 GB RAM" else null
            )
        },
        selectedModelId = "gemma3-4b"
    ))
    override val uiState: StateFlow<ModelSetupUiState> = _uiState.asStateFlow()

    private var downloadJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    override fun loadDeviceProfile() {}

    override fun selectModel(modelId: String) {
        _uiState.value = _uiState.value.copy(selectedModelId = modelId)
    }

    override fun startDownload() {
        val selectedId = _uiState.value.selectedModelId ?: return
        val selection = _uiState.value.modelSelections.firstOrNull { it.model.id == selectedId } ?: return
        val totalMb = selection.model.diskSizeMb.toFloat()

        downloadJob?.cancel()
        downloadJob = scope.launch {
            var percent = 0
            while (percent <= 100) {
                _uiState.value = _uiState.value.copy(
                    downloadState = DownloadStateUi.Downloading(
                        percent = percent,
                        downloadedMb = (totalMb * percent / 100f),
                        totalMb = totalMb
                    )
                )
                delay(200)
                percent += 10
            }
            _uiState.value = _uiState.value.copy(downloadState = DownloadStateUi.Verifying)
            delay(1000)
            _uiState.value = _uiState.value.copy(
                downloadState = DownloadStateUi.Complete,
                downloadedModelIds = _uiState.value.downloadedModelIds + selectedId,
                activeModelId = selectedId
            )
        }
    }

    override fun cancelDownload() {
        downloadJob?.cancel()
        _uiState.value = _uiState.value.copy(downloadState = DownloadStateUi.Idle)
    }

    override fun deleteModel(modelId: String) {
        _uiState.value = _uiState.value.copy(
            downloadedModelIds = _uiState.value.downloadedModelIds - modelId
        )
    }
}

class MockChatViewModel : IChatViewModel {
    private val _uiState = MutableStateFlow(ChatUiState(
        sessions = listOf(
            ChatSessionUi("1", "Anxiety & Breathing Patterns", System.currentTimeMillis() - 1000 * 60 * 60 * 3),
            ChatSessionUi("2", "Overcoming Procrastination", System.currentTimeMillis() - 1000 * 60 * 60 * 24 * 2)
        )
    ))
    override val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main)

    override fun startNewSession() {
        val newSessionId = UUID.randomUUID().toString()
        val newSession = ChatSessionUi(
            id = newSessionId,
            title = "New Session",
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        
        _uiState.value = _uiState.value.copy(
            activeSessionId = newSessionId,
            sessions = listOf(newSession) + _uiState.value.sessions,
            messages = listOf(
                ChatMessageUi(
                    id = UUID.randomUUID().toString(),
                    sessionId = newSessionId,
                    role = ChatMessageRoleUi.ASSISTANT,
                    content = "Hello! I am NeuroGen, your secure companion. I am fully offline and here to support your mental well-being. How are you feeling today?",
                    createdAtEpochMillis = System.currentTimeMillis()
                )
            )
        )
    }

    override fun selectSession(sessionId: String) {
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        _uiState.value = _uiState.value.copy(
            activeSessionId = sessionId,
            messages = listOf(
                ChatMessageUi(
                    id = UUID.randomUUID().toString(),
                    sessionId = sessionId,
                    role = ChatMessageRoleUi.ASSISTANT,
                    content = "Welcome back to your session on '${session.title}'. Let's pick up where we left off.",
                    createdAtEpochMillis = System.currentTimeMillis()
                )
            )
        )
    }

    override fun updateInput(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text)
    }

    override fun sendMessage() {
        val activeId = _uiState.value.activeSessionId ?: return
        val content = _uiState.value.inputText
        if (content.isBlank()) return

        val userMessage = ChatMessageUi(
            id = UUID.randomUUID().toString(),
            sessionId = activeId,
            role = ChatMessageRoleUi.USER,
            content = content,
            createdAtEpochMillis = System.currentTimeMillis()
        )

        // Safety trigger for crisis banner simulation
        val isCrisis = content.contains("suicide", ignoreCase = true) || 
                        content.contains("kill myself", ignoreCase = true) || 
                        content.contains("die", ignoreCase = true)

        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages + userMessage,
            inputText = "",
            isGenerating = true,
            crisisDetected = isCrisis
        )

        scope.launch {
            delay(1500) // typing simulation
            val responseText = if (isCrisis) {
                "I hear you, and I want to support you. You are in a safe space. While I am an AI, there are real people who want to stand by you too. Please let me help you connect with them."
            } else {
                "Thank you for sharing that with me. It is completely natural to feel this way, and we can explore these emotions step by step in our safe offline session."
            }

            val assistantMessage = ChatMessageUi(
                id = UUID.randomUUID().toString(),
                sessionId = activeId,
                role = ChatMessageRoleUi.ASSISTANT,
                content = responseText,
                createdAtEpochMillis = System.currentTimeMillis(),
                isCrisisFlagged = isCrisis
            )

            _uiState.value = _uiState.value.copy(
                messages = _uiState.value.messages + assistantMessage,
                isGenerating = false
            )
        }
    }

    override fun stopGeneration() {
        _uiState.value = _uiState.value.copy(isGenerating = false)
    }
}
