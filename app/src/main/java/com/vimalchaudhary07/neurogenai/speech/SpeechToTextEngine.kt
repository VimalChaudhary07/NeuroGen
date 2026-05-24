package com.vimalchaudhary07.neurogenai.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class SpeechToTextEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    sealed class SttState {
        data object Idle : SttState()
        data object Listening : SttState()
        data class PartialResult(val text: String, val amplitude: Float = 0f) : SttState()
        data class FinalResult(val text: String) : SttState()
        data class Error(val message: String) : SttState()
    }

    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<SttState>(SttState.Idle)
    val state: StateFlow<SttState> = _state.asStateFlow()

    fun startListening() {
        stopListening()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = SttState.Listening
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    _state.value = SttState.PartialResult(partialText(), rmsdB.coerceAtLeast(0f))
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() = Unit

                override fun onError(error: Int) {
                    _state.value = SttState.Error("STT error $error")
                    destroyRecognizer()
                }

                override fun onResults(results: Bundle?) {
                    val text = results.bestRecognitionResult()
                    _state.value = SttState.FinalResult(text)
                    destroyRecognizer()
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults.bestRecognitionResult()
                    if (partial.isNotBlank()) {
                        _state.value = SttState.PartialResult(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            startListening(recognitionIntent())
        }
        _state.value = SttState.Listening
    }

    fun stopListening() {
        recognizer?.stopListening()
        destroyRecognizer()
        _state.value = SttState.Idle
    }

    private fun recognitionIntent(): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

    private fun destroyRecognizer() {
        recognizer?.destroy()
        recognizer = null
    }

    private fun partialText(): String =
        (state.value as? SttState.PartialResult)?.text.orEmpty()

    private fun Bundle?.bestRecognitionResult(): String =
        this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
}
