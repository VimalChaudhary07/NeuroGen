package com.vimalchaudhary07.neurogenai.llm

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

@Singleton
class MediaPipeLlmEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private var llmInference: LlmInference? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    suspend fun initialize(modelId: String) = withContext(Dispatchers.IO) {
        val model = MODEL_CATALOGUE.firstOrNull { it.id == modelId }
        val extension = model?.fileExtension ?: "gguf"
        val modelPath = File(context.filesDir, "models/$modelId.$extension").absolutePath
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(MAX_TOKENS)
            .build()

        try {
            llmInference?.close()
            llmInference = LlmInference.createFromOptions(context, options)
            _isReady.value = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            llmInference?.close()
            llmInference = null
            _isReady.value = false
            throw LlmInitializationException(modelId, e)
        }
    }

    fun generateStream(prompt: String): Flow<String> = callbackFlow {
        val inference = llmInference
        if (inference == null) {
            close(IllegalStateException("LLM not initialized"))
            return@callbackFlow
        }

        _isGenerating.value = true
        inference.generateResponseAsync(prompt) { partial, done ->
            if (partial.isNotEmpty()) {
                trySend(partial)
            }
            if (done) {
                _isGenerating.value = false
                close()
            }
        }

        awaitClose { _isGenerating.value = false }
    }

    fun cancel() {
        llmInference?.close()
        llmInference = null
        _isReady.value = false
        _isGenerating.value = false
    }

    private companion object {
        const val MAX_TOKENS = 8192
    }
}

class LlmInitializationException(
    modelId: String,
    cause: Throwable,
) : RuntimeException("Unable to initialize MediaPipe LLM engine for model '$modelId'.", cause)
