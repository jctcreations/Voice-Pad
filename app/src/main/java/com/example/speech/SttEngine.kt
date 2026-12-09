package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class SttEngineState(
    val isServiceAvailable: Boolean = true,
    val isListening: Boolean = false,
    val isProcessing: Boolean = false,
    val isContinuousActive: Boolean = false,
    val rmsDb: Float = 0f,
    val partialTranscript: String = "",
    val errorCode: Int? = null
)

class SttEngine(
    context: Context,
    private val onFinalTranscript: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    private var shouldContinueLoop = false
    private var activeLanguageTag = ""
    private val restartRunnable = Runnable {
        if (shouldContinueLoop) {
            beginSession(activeLanguageTag)
        }
    }

    private val _state = MutableStateFlow(
        SttEngineState(isServiceAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
    )
    val state: StateFlow<SttEngineState> = _state.asStateFlow()

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.update { it.copy(isServiceAvailable = false) }
            return null
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(listener)
            }
        }
        _state.update { it.copy(isServiceAvailable = true) }
        return recognizer
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.update {
                it.copy(
                    isListening = true,
                    isProcessing = false,
                    errorCode = null,
                    partialTranscript = ""
                )
            }
        }

        override fun onBeginningOfSpeech() {
            _state.update { it.copy(isListening = true, isProcessing = false) }
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.update { it.copy(rmsDb = normalized) }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.update {
                it.copy(isListening = false, isProcessing = true, rmsDb = 0f)
            }
        }

        override fun onError(error: Int) {
            val recoverableInContinuous = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT

            if (shouldContinueLoop && recoverableInContinuous) {
                _state.update {
                    it.copy(
                        isListening = true,
                        isProcessing = false,
                        rmsDb = 0f,
                        partialTranscript = "",
                        errorCode = null
                    )
                }
                scheduleRestart()
                return
            }

            shouldContinueLoop = false
            val shouldSurface = error != SpeechRecognizer.ERROR_CLIENT
            _state.update {
                it.copy(
                    isListening = false,
                    isProcessing = false,
                    isContinuousActive = false,
                    rmsDb = 0f,
                    partialTranscript = "",
                    errorCode = if (shouldSurface) error else null
                )
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            if (best.isNotEmpty()) {
                onFinalTranscript(best)
            }

            if (shouldContinueLoop) {
                _state.update {
                    it.copy(
                        isListening = true,
                        isProcessing = false,
                        rmsDb = 0f,
                        partialTranscript = "",
                        errorCode = null
                    )
                }
                scheduleRestart()
            } else {
                _state.update {
                    it.copy(
                        isListening = false,
                        isProcessing = false,
                        isContinuousActive = false,
                        rmsDb = 0f,
                        partialTranscript = "",
                        errorCode = null
                    )
                }
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                _state.update { it.copy(partialTranscript = partial) }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun scheduleRestart() {
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, 180L)
    }

    fun buildRecognizerIntent(languageTag: String): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            val resolvedTag = languageTag.ifBlank { Locale.getDefault().toLanguageTag() }
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, resolvedTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
        }
    }

    fun startListening(languageTag: String, continuous: Boolean = false) {
        activeLanguageTag = languageTag
        shouldContinueLoop = continuous
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.post {
            beginSession(languageTag)
        }
    }

    private fun beginSession(languageTag: String) {
        val rec = ensureRecognizer()
        if (rec == null) {
            shouldContinueLoop = false
            _state.update { it.copy(isListening = false, isContinuousActive = false) }
            return
        }
        _state.update {
            it.copy(
                isListening = true,
                isProcessing = false,
                isContinuousActive = shouldContinueLoop,
                errorCode = null,
                partialTranscript = ""
            )
        }
        runCatching {
            rec.startListening(buildRecognizerIntent(languageTag))
        }.onFailure {
            shouldContinueLoop = false
            _state.update {
                it.copy(
                    isListening = false,
                    isProcessing = false,
                    isContinuousActive = false,
                    errorCode = SpeechRecognizer.ERROR_CLIENT
                )
            }
        }
    }

    fun stopListening() {
        shouldContinueLoop = false
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            _state.update {
                it.copy(
                    isListening = false,
                    isProcessing = true,
                    isContinuousActive = false,
                    rmsDb = 0f
                )
            }
        }
    }

    fun cancelListening() {
        shouldContinueLoop = false
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.post {
            runCatching { recognizer?.cancel() }
            _state.update {
                it.copy(
                    isListening = false,
                    isProcessing = false,
                    isContinuousActive = false,
                    rmsDb = 0f,
                    partialTranscript = ""
                )
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorCode = null) }
    }

    fun destroy() {
        shouldContinueLoop = false
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.post {
            runCatching {
                recognizer?.cancel()
                recognizer?.destroy()
            }
            recognizer = null
        }
    }
}
