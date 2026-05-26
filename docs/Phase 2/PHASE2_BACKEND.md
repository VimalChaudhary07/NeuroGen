# PHASE 2 — Backend Agent | AI Chat Engine + Voice
## Start after Phase 1 is complete and pushed to main

---

You are the Backend Agent for NeuroGen. Phase 1 is complete.
Now implement the AI inference engine, chat ViewModel, crisis detection, and speech.

Pull latest: `git pull origin main`

---

## TASK 1 — LLM Inference Engine

Create `llm/MediaPipeLlmEngine.kt`:
```kotlin
@Singleton
class MediaPipeLlmEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var llmInference: LlmInference? = null
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    suspend fun initialize(modelId: String) = withContext(Dispatchers.IO) {
        val modelPath = File(context.filesDir, "models/$modelId.bin").absolutePath
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(8192)
            .setTemperature(0.75f)
            .setTopK(40)
            .build()
        llmInference = LlmInference.createFromOptions(context, options)
        _isReady.value = true
    }

    fun generateStream(prompt: String): Flow<String> = callbackFlow {
        _isGenerating.value = true
        llmInference?.generateResponseAsync(prompt) { partial, done ->
            partial?.let { trySend(it) }
            if (done) {
                _isGenerating.value = false
                close()
            }
        } ?: close(IllegalStateException("LLM not initialized"))
        awaitClose { _isGenerating.value = false }
    }

    fun cancel() { llmInference?.close(); _isGenerating.value = false }
}
```

Commit: `[BE] Phase 2 Task 1: MediaPipeLlmEngine with streaming token Flow`

---

## TASK 2 — Crisis Detector (Pre-LLM Filter)

Create `domain/CrisisDetector.kt`:
```kotlin
object CrisisDetector {
    private val keywords = setOf(
        "kill myself", "want to die", "end my life", "suicide", "self harm",
        "hurt myself", "can't go on", "no reason to live", "overdose",
        "not worth living", "better off dead", "end it all", "disappear forever",
        "don't want to be here", "life is not worth", "end the pain"
    )
    fun detect(text: String): Boolean =
        keywords.any { text.lowercase().contains(it) }
}
```

Create `domain/CrisisResponseProvider.kt`:
```kotlin
object CrisisResponseProvider {
    // Hardcoded — never from LLM
    val message = """
        I hear you, and I'm here with you right now.
        What you're feeling is real and it matters deeply.
        Please reach out to someone who can support you:
        
        📞 iCall (India): 9152987821
        📞 Vandrevala Foundation: 1860-2662-345 (24/7)
        📞 AASRA: 9820466627
        📞 International: findahelpline.com
        
        You don't have to face this alone.
    """.trimIndent()
}
```

Commit: `[BE] Phase 2 Task 2: CrisisDetector + hardcoded CrisisResponseProvider`

---

## TASK 3 — Prompt Builder (Context Window Manager)

Create `llm/PromptBuilder.kt`:
```kotlin
object PromptBuilder {
    private const val MAX_HISTORY_EXCHANGES = 8

    fun build(
        systemPrompt: String,
        userName: String,
        sessionNumber: Int,
        firstSessionDate: String,
        messages: List<UiMessage>,
        moodContext: String = "",
        wearableContext: String = "",
        timeContext: String = ""
    ): String {
        val filledPrompt = systemPrompt
            .replace("{USER_NAME}", userName)
            .replace("{SESSION_NUMBER}", sessionNumber.toString())
            .replace("{FIRST_SESSION_DATE}", firstSessionDate)
            .replace("{MOOD_CONTEXT}", moodContext.ifEmpty { "No mood data yet" })
            .replace("{WEARABLE_CONTEXT}", wearableContext.ifEmpty { "No wearable connected" })
            .replace("{TIME_CONTEXT}", timeContext)

        // Keep only last MAX_HISTORY_EXCHANGES * 2 messages (user+assistant pairs)
        val recentMessages = if (messages.size > MAX_HISTORY_EXCHANGES * 2) {
            messages.takeLast(MAX_HISTORY_EXCHANGES * 2)
        } else messages

        val history = recentMessages.joinToString("\n") { msg ->
            if (msg.role == "user") "User: ${msg.content}"
            else "NeuroGen: ${msg.content}"
        }

        return "$filledPrompt\n\nConversation:\n$history\nNeuroGen:"
    }
}
```

Commit: `[BE] Phase 2 Task 3: PromptBuilder with 8-exchange sliding window`

---

## TASK 4 — Chat Repository

Create `repository/ChatRepository.kt`:
```kotlin
@Singleton
class ChatRepository @Inject constructor(
    private val chatSessionDao: ChatSessionDao,
    private val chatMessageDao: ChatMessageDao,
    private val llmEngine: MediaPipeLlmEngine,
    private val promptBuilder: PromptBuilder
) {
    suspend fun startSession(): ChatSession { /* create + insert */ }
    suspend fun endSession(sessionId: String, summary: String) { /* update */ }
    fun getMessages(sessionId: String): Flow<List<ChatMessage>> =
        chatMessageDao.getMessagesBySession(sessionId)
    suspend fun insertMessage(message: ChatMessage) = chatMessageDao.insert(message)
    fun generateResponse(prompt: String): Flow<String> = llmEngine.generateStream(prompt)
    fun cancelGeneration() = llmEngine.cancel()
}
```

Commit: `[BE] Phase 2 Task 4: ChatRepository connecting DB + LLM engine`

---

## TASK 5 — Chat ViewModel Implementation

Create `viewmodel/ChatViewModel.kt` implementing `IChatViewModel`:
```kotlin
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val userProfileRepository: UserProfileRepository,
    private val crisisDetector: CrisisDetector,
    private val speechEngine: SpeechToTextEngine
) : ViewModel(), IChatViewModel {

    private val _uiState = MutableStateFlow(ChatUiState())
    override val chatUiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    override fun sendMessage(text: String) {
        viewModelScope.launch {
            // 1. ALWAYS check crisis FIRST
            if (CrisisDetector.detect(text)) {
                _uiState.update { it.copy(crisisDetected = true) }
                // Insert crisis response as assistant message
                insertMessage("assistant", CrisisResponseProvider.message)
                return@launch
            }
            // 2. Insert user message
            insertMessage("user", text)
            // 3. Build prompt
            val prompt = buildPrompt()
            // 4. Stream LLM response
            _uiState.update { it.copy(isStreaming = true, streamingText = "") }
            var fullResponse = ""
            chatRepository.generateResponse(prompt)
                .collect { token ->
                    fullResponse += token
                    _uiState.update { it.copy(streamingText = fullResponse) }
                }
            // 5. Save complete response
            insertMessage("assistant", fullResponse)
            _uiState.update { it.copy(isStreaming = false, streamingText = "") }
        }
    }

    // Session timer — increment every second when session is active
    // Breathing break — set breathingBreakAvailable=true after 15 minutes
    // Voice: startVoiceInput/stopVoiceInput delegates to SpeechToTextEngine
}
```

Commit: `[BE] Phase 2 Task 5: ChatViewModel — crisis filter, streaming, session timer`

---

## TASK 6 — Speech: STT + TTS

Create `speech/SpeechToTextEngine.kt`:
```kotlin
@Singleton
class SpeechToTextEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    sealed class SttState {
        object Idle : SttState()
        object Listening : SttState()
        data class PartialResult(val text: String) : SttState()
        data class FinalResult(val text: String) : SttState()
        data class Error(val message: String) : SttState()
    }

    private val _state = MutableStateFlow<SttState>(SttState.Idle)
    val state: StateFlow<SttState> = _state.asStateFlow()

    // MANDATORY: EXTRA_PREFER_OFFLINE = true — no network STT
    fun startListening() {
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onPartialResults(results: Bundle?) {
                val partial = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                partial?.let { _state.value = SttState.PartialResult(it) }
            }
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                _state.value = SttState.FinalResult(text)
            }
            override fun onError(error: Int) { _state.value = SttState.Error("STT error $error") }
            // implement all other RecognitionListener methods as no-ops
        })
        _state.value = SttState.Listening
        recognizer.startListening(intent)
    }
    fun stopListening() { /* stop recognizer */ }
}
```

Create `speech/TextToSpeechEngine.kt`:
```kotlin
@Singleton
class TextToSpeechEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var tts: TextToSpeech? = null
    private var speechRate: Float = 1.0f

    fun init() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
            }
        }
    }
    fun speak(text: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null) }
    fun stop() { tts?.stop() }
    fun setSpeed(rate: Float) { speechRate = rate; tts?.setSpeechRate(rate) }
    fun shutdown() { tts?.shutdown() }
}
```

Update `IChatViewModel` to expose `voiceState: StateFlow<VoiceUiState>`.
Publish `model/VoiceUiState.kt`:
```kotlin
data class VoiceUiState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val amplitude: Float = 0f  // for waveform animation in UI
)
```

Commit: `[BE] Phase 2 Task 6: SpeechToTextEngine (offline) + TextToSpeechEngine`

---

## TASK 7 — Model Download Manager

Create `llm/ModelDownloadManager.kt`:
```kotlin
@Singleton
class ModelDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _downloadState = MutableStateFlow<DownloadStateUi>(DownloadStateUi.Idle)
    val downloadState: StateFlow<DownloadStateUi> = _downloadState.asStateFlow()

    suspend fun downloadModel(model: LlmModel) = withContext(Dispatchers.IO) {
        val destFile = File(context.filesDir, "models/${model.id}.bin")
        destFile.parentFile?.mkdirs()
        try {
            val url = URL(model.downloadUrl)
            val conn = url.openConnection() as HttpURLConnection
            val totalBytes = conn.contentLength.toLong()
            var downloadedBytes = 0L
            conn.inputStream.use { input ->
                destFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        val percent = ((downloadedBytes * 100) / totalBytes).toInt()
                        _downloadState.value = DownloadStateUi.Downloading(
                            percent = percent,
                            downloadedMb = downloadedBytes / 1024f / 1024f,
                            totalMb = totalBytes / 1024f / 1024f
                        )
                    }
                }
            }
            _downloadState.value = DownloadStateUi.Verifying
            // TODO: SHA-256 checksum verification
            _downloadState.value = DownloadStateUi.Complete
        } catch (e: Exception) {
            destFile.delete()
            _downloadState.value = DownloadStateUi.Failed(e.message ?: "Unknown error")
        }
    }

    fun isModelDownloaded(modelId: String) =
        File(context.filesDir, "models/$modelId.bin").exists()

    fun deleteModel(modelId: String) {
        File(context.filesDir, "models/$modelId.bin").delete()
    }
}
```

Commit: `[BE] Phase 2 Task 7: ModelDownloadManager with streaming progress`

---

## TASK 8 — Publish Updated Interfaces

Update `interfaces/IChatViewModel.kt` — add `voiceState` field.
Publish `interfaces/IModelSetupViewModel.kt` — implemented in `ModelSetupViewModel.kt`.

Create `viewmodel/ModelSetupViewModel.kt` implementing `IModelSetupViewModel`.

Commit: `[BE] Phase 2 Task 8: ModelSetupViewModel implementation + updated interfaces`

---

## PHASE 2 FINAL — CHANGELOG + Push

```markdown
### Backend - [TODAY'S DATE]
- MediaPipeLlmEngine: streaming token generation via callbackFlow
- CrisisDetector: 15 keyword patterns — runs before every LLM call
- CrisisResponseProvider: hardcoded India + international helplines
- PromptBuilder: 8-exchange sliding window with system prompt injection
- ChatRepository: DB + LLM bridge
- ChatViewModel: crisis → user message → LLM stream → save response
- SpeechToTextEngine: offline STT with EXTRA_PREFER_OFFLINE=true
- TextToSpeechEngine: on-device TTS with configurable speed
- ModelDownloadManager: streaming download with MB progress + state Flow
- ModelSetupViewModel: full implementation
- Published: VoiceUiState — UI Agent can build voice waveform
```

Push: `git push origin main`

Write in repo: **"[Backend] Phase 2 complete — Chat engine, voice, model download working."**