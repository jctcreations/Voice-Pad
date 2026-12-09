package com.example.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class VoiceOption(
    val name: String,
    val friendlyLabel: String,
    val displayLanguage: String,
    val localeTag: String,
    val requiresNetwork: Boolean,
    val quality: Int
)

data class TextChunk(
    val index: Int,
    val text: String,
    val startOffset: Int,
    val endOffset: Int
)

data class TtsEngineState(
    val isReady: Boolean = false,
    val isUnavailable: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val isExporting: Boolean = false,
    val spokenRange: IntRange? = null,
    val currentChunkIndex: Int = 0,
    val totalChunks: Int = 0,
    val availableVoices: List<VoiceOption> = emptyList(),
    val activeVoiceName: String = "",
    val activeLanguageLabel: String = "",
    val activeVoiceDisplayLabel: String = "",
    val errorMessage: String? = null
)

class TtsEngine(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var rawVoices: Map<String, Voice> = emptyMap()

    private val _state = MutableStateFlow(TtsEngineState())
    val state: StateFlow<TtsEngineState> = _state.asStateFlow()

    private var pendingRate: Float = 1.0f
    private var pendingPitch: Float = 1.0f
    private var pendingVoiceName: String = ""

    private var activeChunks: List<TextChunk> = emptyList()
    private var activeUtteranceChunkMap = ConcurrentHashMap<String, Int>()
    private var exportWaiters = ConcurrentHashMap<String, CompletableDeferred<Result<File>>>()
    private var exportFileTargets = ConcurrentHashMap<String, File>()
    private var suppressStopAdvance: Boolean = false

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureEngine()
            } else {
                _state.update {
                    it.copy(
                        isReady = false,
                        isUnavailable = true,
                        errorMessage = "Text-to-Speech engine failed to initialize (code $status)."
                    )
                }
            }
        }
    }

    private fun configureEngine() {
        val engine = tts ?: return
        val defaultLocale = Locale.getDefault()
        val langResult = engine.setLanguage(defaultLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }

        engine.setSpeechRate(pendingRate)
        engine.setPitch(pendingPitch)

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId != null && exportWaiters.containsKey(utteranceId)) return
                val chunkIdx = utteranceId?.let { activeUtteranceChunkMap[it] } ?: _state.value.currentChunkIndex
                _state.update {
                    it.copy(
                        isSpeaking = true,
                        isPaused = false,
                        currentChunkIndex = chunkIdx,
                        spokenRange = null,
                        errorMessage = null
                    )
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId != null) {
                    val waiter = exportWaiters.remove(utteranceId)
                    val targetFile = exportFileTargets.remove(utteranceId)
                    if (waiter != null) {
                        if (targetFile != null && targetFile.exists() && targetFile.length() > 0L) {
                            waiter.complete(Result.success(targetFile))
                        } else {
                            waiter.complete(Result.failure(IllegalStateException("Audio file was empty.")))
                        }
                        return
                    }
                }

                val finishedIdx = utteranceId?.let { activeUtteranceChunkMap.remove(it) } ?: return
                if (suppressStopAdvance) return

                val nextIdx = finishedIdx + 1
                if (nextIdx < activeChunks.size) {
                    speakChunk(nextIdx)
                } else {
                    _state.update {
                        it.copy(
                            isSpeaking = false,
                            isPaused = false,
                            currentChunkIndex = 0,
                            totalChunks = 0,
                            spokenRange = null
                        )
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleUtteranceError(utteranceId, -1)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleUtteranceError(utteranceId, errorCode)
            }

            override fun onRangeStart(
                utteranceId: String?,
                start: Int,
                end: Int,
                frame: Int
            ) {
                if (utteranceId != null && exportWaiters.containsKey(utteranceId)) return
                val chunkIdx = utteranceId?.let { activeUtteranceChunkMap[it] } ?: _state.value.currentChunkIndex
                val chunk = activeChunks.getOrNull(chunkIdx) ?: return
                if (start in 0 until end) {
                    val globalStart = chunk.startOffset + start
                    val globalEnd = (chunk.startOffset + end).coerceAtMost(chunk.endOffset)
                    if (globalStart < globalEnd) {
                        _state.update { it.copy(spokenRange = globalStart until globalEnd) }
                    }
                }
            }
        })

        refreshVoices(engine)
        if (pendingVoiceName.isNotEmpty()) {
            applyVoice(pendingVoiceName)
        }
    }

    private fun handleUtteranceError(utteranceId: String?, errorCode: Int) {
        if (utteranceId != null) {
            val waiter = exportWaiters.remove(utteranceId)
            exportFileTargets.remove(utteranceId)
            if (waiter != null) {
                waiter.complete(Result.failure(IllegalStateException("Synthesis error (code $errorCode).")))
                return
            }
            activeUtteranceChunkMap.remove(utteranceId)
        }
        _state.update {
            it.copy(
                isSpeaking = false,
                isPaused = false,
                spokenRange = null,
                errorMessage = "Speech playback error (code $errorCode)."
            )
        }
    }

    fun refreshAvailableVoices() {
        val engine = tts ?: return
        if (_state.value.isReady) {
            refreshVoices(engine)
        }
    }

    private fun refreshVoices(engine: TextToSpeech) {
        val rawList = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val installedVoices = rawList.filter { voice ->
            val features = runCatching { voice.features }.getOrNull()
            features == null || !features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }.ifEmpty { rawList }

        val sorted = installedVoices.sortedWith(
            compareBy<Voice>(
                { it.locale.displayName },
                { it.isNetworkConnectionRequired },
                { -it.quality },
                { it.name }
            )
        )

        rawVoices = sorted.associateBy { it.name }

        val countsByLocale = mutableMapOf<String, Int>()
        val options = sorted.map { voice ->
            val langLabel = voice.locale.displayName.ifBlank { voice.locale.toLanguageTag() }
            val localeKey = voice.locale.toLanguageTag()
            val indexInLocale = (countsByLocale[localeKey] ?: 0) + 1
            countsByLocale[localeKey] = indexInLocale
            val friendly = "$langLabel • Voice $indexInLocale"

            VoiceOption(
                name = voice.name,
                friendlyLabel = friendly,
                displayLanguage = langLabel,
                localeTag = localeKey,
                requiresNetwork = voice.isNetworkConnectionRequired,
                quality = voice.quality
            )
        }

        val currentVoice = runCatching { engine.voice }.getOrNull()
        val activeName = pendingVoiceName.ifBlank { currentVoice?.name.orEmpty() }
        val activeOpt = options.firstOrNull { it.name == activeName }
        val defaultLang = currentVoice?.locale?.displayName ?: Locale.getDefault().displayName

        _state.update {
            it.copy(
                isReady = true,
                isUnavailable = false,
                availableVoices = options,
                activeVoiceName = if (pendingVoiceName.isBlank()) "" else activeName,
                activeLanguageLabel = activeOpt?.displayLanguage ?: defaultLang,
                activeVoiceDisplayLabel = activeOpt?.friendlyLabel ?: defaultLang
            )
        }
    }

    fun applySettings(rate: Float, pitch: Float, voiceName: String) {
        pendingRate = rate.coerceIn(0.5f, 2.0f)
        pendingPitch = pitch.coerceIn(0.5f, 2.0f)
        pendingVoiceName = voiceName

        val engine = tts ?: return
        if (!_state.value.isReady) return

        engine.setSpeechRate(pendingRate)
        engine.setPitch(pendingPitch)
        if (voiceName != _state.value.activeVoiceName) {
            applyVoice(voiceName)
        }
    }

    private fun applyVoice(voiceName: String) {
        val engine = tts ?: return
        if (voiceName.isBlank()) {
            val defaultLocale = Locale.getDefault()
            engine.language = defaultLocale
            val resolved = runCatching { engine.voice }.getOrNull()
            val langLabel = resolved?.locale?.displayName ?: defaultLocale.displayName
            _state.update {
                it.copy(
                    activeVoiceName = "",
                    activeLanguageLabel = langLabel,
                    activeVoiceDisplayLabel = langLabel
                )
            }
            return
        }

        val voice = rawVoices[voiceName] ?: return
        val result = engine.setVoice(voice)
        if (result != TextToSpeech.ERROR) {
            val option = _state.value.availableVoices.firstOrNull { it.name == voice.name }
            val langLabel = voice.locale.displayName.ifBlank { voice.locale.toLanguageTag() }
            _state.update {
                it.copy(
                    activeVoiceName = voice.name,
                    activeLanguageLabel = langLabel,
                    activeVoiceDisplayLabel = option?.friendlyLabel ?: langLabel
                )
            }
        }
    }

    fun speak(text: String, startChunkIndex: Int = 0) {
        if (text.isBlank()) return
        val engine = tts
        if (engine == null || !_state.value.isReady) {
            _state.update { it.copy(errorMessage = "Voice engine is still starting up.") }
            return
        }

        val chunks = splitIntoChunks(text)
        if (chunks.isEmpty()) return

        suppressStopAdvance = true
        engine.stop()
        activeUtteranceChunkMap.clear()
        suppressStopAdvance = false

        activeChunks = chunks
        val clampedStart = startChunkIndex.coerceIn(0, chunks.lastIndex)

        engine.setSpeechRate(pendingRate)
        engine.setPitch(pendingPitch)

        _state.update {
            it.copy(
                isSpeaking = true,
                isPaused = false,
                currentChunkIndex = clampedStart,
                totalChunks = chunks.size,
                spokenRange = null,
                errorMessage = null
            )
        }
        speakChunk(clampedStart)
    }

    private fun speakChunk(index: Int) {
        val engine = tts ?: return
        val chunk = activeChunks.getOrNull(index) ?: return
        val utteranceId = UUID.randomUUID().toString()
        activeUtteranceChunkMap[utteranceId] = index

        _state.update {
            it.copy(
                isSpeaking = true,
                isPaused = false,
                currentChunkIndex = index,
                totalChunks = activeChunks.size
            )
        }

        val result = engine.speak(chunk.text, TextToSpeech.QUEUE_FLUSH, Bundle(), utteranceId)
        if (result == TextToSpeech.ERROR) {
            activeUtteranceChunkMap.remove(utteranceId)
            _state.update {
                it.copy(
                    isSpeaking = false,
                    isPaused = false,
                    errorMessage = "Unable to start speech playback."
                )
            }
        }
    }

    fun pause() {
        if (!_state.value.isSpeaking || activeChunks.isEmpty()) return
        suppressStopAdvance = true
        tts?.stop()
        activeUtteranceChunkMap.clear()
        suppressStopAdvance = false
        _state.update {
            it.copy(
                isSpeaking = false,
                isPaused = true,
                spokenRange = null
            )
        }
    }

    fun resume() {
        if (!_state.value.isPaused || activeChunks.isEmpty()) return
        val resumeIndex = _state.value.currentChunkIndex.coerceIn(0, activeChunks.lastIndex)
        speakChunk(resumeIndex)
    }

    fun skipNext() {
        if (activeChunks.isEmpty()) return
        val nextIndex = (_state.value.currentChunkIndex + 1).coerceAtMost(activeChunks.lastIndex)
        seekToChunk(nextIndex)
    }

    fun skipPrevious() {
        if (activeChunks.isEmpty()) return
        val prevIndex = (_state.value.currentChunkIndex - 1).coerceAtLeast(0)
        seekToChunk(prevIndex)
    }

    fun seekToChunk(index: Int) {
        if (activeChunks.isEmpty()) return
        val target = index.coerceIn(0, activeChunks.lastIndex)
        val wasPaused = _state.value.isPaused && !_state.value.isSpeaking
        suppressStopAdvance = true
        tts?.stop()
        activeUtteranceChunkMap.clear()
        suppressStopAdvance = false

        if (wasPaused) {
            _state.update {
                it.copy(
                    currentChunkIndex = target,
                    spokenRange = null
                )
            }
        } else {
            speakChunk(target)
        }
    }

    fun stop() {
        suppressStopAdvance = true
        tts?.stop()
        activeUtteranceChunkMap.clear()
        suppressStopAdvance = false
        activeChunks = emptyList()
        _state.update {
            it.copy(
                isSpeaking = false,
                isPaused = false,
                currentChunkIndex = 0,
                totalChunks = 0,
                spokenRange = null
            )
        }
    }

    suspend fun exportToWav(text: String, outputFile: File): Result<File> = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter text before exporting."))
        }
        val engine = tts
        if (engine == null || !_state.value.isReady) {
            return@withContext Result.failure(IllegalStateException("Voice engine is not ready yet."))
        }

        // Android synthesizeToFile safely supports up to ~3900 chars per call.
        val safeText = if (trimmed.length > 3800) trimmed.take(3800) else trimmed
        val utteranceId = "export_${UUID.randomUUID()}"
        val deferred = CompletableDeferred<Result<File>>()
        exportWaiters[utteranceId] = deferred
        exportFileTargets[utteranceId] = outputFile

        _state.update { it.copy(isExporting = true) }
        try {
            outputFile.parentFile?.mkdirs()
            if (outputFile.exists()) outputFile.delete()
            engine.setSpeechRate(pendingRate)
            engine.setPitch(pendingPitch)
            val status = engine.synthesizeToFile(safeText, Bundle(), outputFile, utteranceId)
            if (status == TextToSpeech.ERROR) {
                exportWaiters.remove(utteranceId)
                exportFileTargets.remove(utteranceId)
                return@withContext Result.failure(IllegalStateException("TTS synthesis failed to start."))
            }
            deferred.await()
        } finally {
            _state.update { it.copy(isExporting = false) }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun shutdown() {
        suppressStopAdvance = true
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        activeUtteranceChunkMap.clear()
        exportWaiters.clear()
        exportFileTargets.clear()
        tts = null
    }

    companion object {
        private const val MAX_CHUNK_CHARS = 3200
        private val SENTENCE_REGEX = Regex("[^.!?\\n]+(?:[.!?]+|\\n+|$)")

        fun splitIntoChunks(fullText: String): List<TextChunk> {
            if (fullText.isBlank()) return emptyList()
            val rawSegments = mutableListOf<TextChunk>()
            var idx = 0

            for (match in SENTENCE_REGEX.findAll(fullText)) {
                val raw = match.value
                val trimmedStartOffset = raw.indexOfFirst { !it.isWhitespace() }
                if (trimmedStartOffset < 0) continue
                val trimmedEndOffset = raw.indexOfLast { !it.isWhitespace() } + 1
                val clean = raw.substring(trimmedStartOffset, trimmedEndOffset)
                val absStart = match.range.first + trimmedStartOffset
                val absEnd = match.range.first + trimmedEndOffset

                if (clean.length <= MAX_CHUNK_CHARS) {
                    rawSegments += TextChunk(
                        index = idx++,
                        text = clean,
                        startOffset = absStart,
                        endOffset = absEnd
                    )
                } else {
                    var cursor = 0
                    while (cursor < clean.length) {
                        val end = (cursor + MAX_CHUNK_CHARS).coerceAtMost(clean.length)
                        val slice = clean.substring(cursor, end)
                        rawSegments += TextChunk(
                            index = idx++,
                            text = slice,
                            startOffset = absStart + cursor,
                            endOffset = absStart + end
                        )
                        cursor = end
                    }
                }
            }
            return rawSegments
        }
    }
}
