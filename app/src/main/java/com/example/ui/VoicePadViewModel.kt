package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTextAction
import com.example.data.AiTextRepository
import com.example.data.AiTransformResult
import com.example.data.PlaceholderAiTextRepository
import com.example.data.SpeechSettingsRepository
import com.example.data.VoiceSettings
import com.example.data.local.SavedItemEntity
import com.example.data.local.SavedItemsRepository
import com.example.data.local.VoicePadDatabase
import com.example.speech.PlaybackNotificationBridge
import com.example.speech.SttEngine
import com.example.speech.SttEngineState
import com.example.speech.TtsEngine
import com.example.speech.TtsEngineState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class StudioTab {
    SPEAK,
    TRANSCRIBE,
    CONVERSE,
    PHRASES
}

enum class DictationTarget {
    TRANSCRIBE_PAD,
    SPEAK_PAD,
    CONVERSE_PARTNER
}

enum class LibraryFilter {
    ALL,
    PHRASEBOARD,
    HISTORY
}

data class VoicePadUiState(
    val activeTab: StudioTab = StudioTab.SPEAK,
    val speakText: String = "",
    val transcribedText: String = "",
    val conversePartnerDisplay: String = "",
    val converseHeardText: String = "",
    val converseReplyDraft: String = "",
    val isPartnerFlipped: Boolean = false,
    val dictationTarget: DictationTarget = DictationTarget.TRANSCRIBE_PAD,
    val settings: VoiceSettings = VoiceSettings(),
    val ttsState: TtsEngineState = TtsEngineState(),
    val sttState: SttEngineState = SttEngineState(),
    val savedItems: List<SavedItemEntity> = emptyList(),
    val pinnedPhrases: List<SavedItemEntity> = emptyList(),
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val libraryQuery: String = "",
    val hasRecordAudioPermission: Boolean = false,
    val aiTransformResult: AiTransformResult? = null,
    val isAiTransforming: Boolean = false
)

class VoicePadViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SpeechSettingsRepository(application)
    private val savedItemsRepository = SavedItemsRepository(
        VoicePadDatabase.getInstance(application).savedItemDao()
    )
    private val aiTextRepository: AiTextRepository = PlaceholderAiTextRepository()

    private val ttsEngine = TtsEngine(application)
    private val sttEngine = SttEngine(application) { finalTranscript ->
        handleFinalTranscript(finalTranscript)
    }

    private val activeTabFlow = MutableStateFlow(StudioTab.SPEAK)
    private val speakTextFlow = MutableStateFlow("")
    private val transcribedTextFlow = MutableStateFlow("")
    private val conversePartnerDisplayFlow = MutableStateFlow("")
    private val converseHeardTextFlow = MutableStateFlow("")
    private val converseReplyDraftFlow = MutableStateFlow("")
    private val isPartnerFlippedFlow = MutableStateFlow(false)
    private val dictationTargetFlow = MutableStateFlow(DictationTarget.TRANSCRIBE_PAD)
    private val libraryFilterFlow = MutableStateFlow(LibraryFilter.ALL)
    private val libraryQueryFlow = MutableStateFlow("")
    private val permissionGrantedFlow = MutableStateFlow(false)
    private val aiResultFlow = MutableStateFlow<AiTransformResult?>(null)
    private val isAiTransformingFlow = MutableStateFlow(false)

    private var lastPlaybackNotifKey: String = ""

    init {
        viewModelScope.launch {
            savedItemsRepository.seedStarterPhrasesIfEmpty()
        }

        PlaybackNotificationBridge.listener = object : PlaybackNotificationBridge.Listener {
            override fun onNotificationPlayPause() {
                val currentTts = ttsEngine.state.value
                if (currentTts.isSpeaking) {
                    ttsEngine.pause()
                } else if (currentTts.isPaused) {
                    ttsEngine.resume()
                }
            }

            override fun onNotificationNext() {
                ttsEngine.skipNext()
            }

            override fun onNotificationStop() {
                ttsEngine.stop()
            }
        }
    }

    private val textWorkspaceFlow = combine(
        combine(
            activeTabFlow,
            speakTextFlow,
            transcribedTextFlow,
            conversePartnerDisplayFlow
        ) { tab, speakText, transcribedText, partnerDisplay ->
            WorkspacePartOne(tab, speakText, transcribedText, partnerDisplay)
        },
        converseHeardTextFlow,
        converseReplyDraftFlow,
        isPartnerFlippedFlow,
        dictationTargetFlow
    ) { partOne, heardText, replyDraft, isFlipped, target ->
        WorkspaceSlice(
            tab = partOne.tab,
            speakText = partOne.speakText,
            transcribedText = partOne.transcribedText,
            conversePartnerDisplay = partOne.partnerDisplay,
            converseHeardText = heardText,
            converseReplyDraft = replyDraft,
            isPartnerFlipped = isFlipped,
            dictationTarget = target
        )
    }

    private val libraryAndAiFlow = combine(
        combine(
            savedItemsRepository.allItems,
            savedItemsRepository.pinnedPhrases
        ) { allItems, pinned -> allItems to pinned },
        libraryFilterFlow,
        libraryQueryFlow,
        aiResultFlow,
        isAiTransformingFlow
    ) { itemsPair, filter, query, aiResult, isAiTransforming ->
        LibraryAiSlice(
            savedItems = itemsPair.first,
            pinnedPhrases = itemsPair.second,
            filter = filter,
            query = query,
            aiResult = aiResult,
            isAiTransforming = isAiTransforming
        )
    }

    val uiState: StateFlow<VoicePadUiState> = combine(
        combine(
            textWorkspaceFlow,
            libraryAndAiFlow
        ) { workspace, library -> workspace to library },
        settingsRepository.settingsFlow,
        ttsEngine.state,
        sttEngine.state,
        permissionGrantedFlow
    ) { (workspace, library), settings, ttsState, sttState, hasPerm ->
        ttsEngine.applySettings(
            rate = settings.speechRate,
            pitch = settings.speechPitch,
            voiceName = settings.selectedVoiceName
        )

        syncPlaybackNotification(ttsState)

        VoicePadUiState(
            activeTab = workspace.tab,
            speakText = workspace.speakText,
            transcribedText = workspace.transcribedText,
            conversePartnerDisplay = workspace.conversePartnerDisplay,
            converseHeardText = workspace.converseHeardText,
            converseReplyDraft = workspace.converseReplyDraft,
            isPartnerFlipped = workspace.isPartnerFlipped,
            dictationTarget = workspace.dictationTarget,
            settings = settings,
            ttsState = ttsState,
            sttState = sttState,
            savedItems = library.savedItems,
            pinnedPhrases = library.pinnedPhrases,
            libraryFilter = library.filter,
            libraryQuery = library.query,
            hasRecordAudioPermission = hasPerm,
            aiTransformResult = library.aiResult,
            isAiTransforming = library.isAiTransforming
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VoicePadUiState()
    )

    private fun syncPlaybackNotification(ttsState: TtsEngineState) {
        val active = ttsState.isSpeaking || ttsState.isPaused
        val key = "${ttsState.isSpeaking}|${ttsState.isPaused}|${ttsState.currentChunkIndex}|${ttsState.totalChunks}"
        if (key == lastPlaybackNotifKey) return
        if (!active && lastPlaybackNotifKey.isEmpty()) return
        lastPlaybackNotifKey = if (active) key else ""

        val subtitle = if (ttsState.totalChunks > 1) {
            "Sentence ${ttsState.currentChunkIndex + 1} of ${ttsState.totalChunks}"
        } else {
            ttsState.activeLanguageLabel
        }
        PlaybackNotificationBridge.syncState(
            context = getApplication(),
            isSpeaking = ttsState.isSpeaking,
            isPaused = ttsState.isPaused,
            subtitle = subtitle
        )
    }

    fun selectTab(tab: StudioTab) {
        activeTabFlow.value = tab
    }

    fun updatePermissionGranted(granted: Boolean) {
        permissionGrantedFlow.value = granted
    }

    fun handleIncomingSharedText(sharedText: String) {
        val cleaned = sharedText.trim()
        if (cleaned.isEmpty()) return
        speakTextFlow.value = cleaned
        activeTabFlow.value = StudioTab.SPEAK
    }

    fun updateSpeakText(text: String) {
        speakTextFlow.value = text
    }

    fun appendToSpeakText(text: String) {
        val current = speakTextFlow.value
        speakTextFlow.value = mergeText(current, text, append = true)
    }

    fun updateTranscribedText(text: String) {
        transcribedTextFlow.value = text
    }

    fun updateConverseReplyDraft(text: String) {
        converseReplyDraftFlow.value = text
    }

    fun togglePartnerFlip() {
        isPartnerFlippedFlow.update { !it }
    }

    fun speakConverseReply(text: String = converseReplyDraftFlow.value) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        conversePartnerDisplayFlow.value = cleaned
        if (text == converseReplyDraftFlow.value) {
            converseReplyDraftFlow.value = ""
        }
        speakCustomText(cleaned, recordHistory = true)
    }

    fun speakCurrentText() {
        val text = speakTextFlow.value.trim()
        if (text.isEmpty()) return
        if (uiState.value.sttState.isListening) {
            sttEngine.cancelListening()
        }
        ttsEngine.speak(text)
        recordHistory(text, "Spoken")
    }

    fun speakCustomText(text: String, recordHistory: Boolean = true) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (uiState.value.sttState.isListening) {
            sttEngine.cancelListening()
        }
        ttsEngine.speak(trimmed)
        if (recordHistory) {
            recordHistory(trimmed, "Spoken")
        }
    }

    fun pauseSpeaking() = ttsEngine.pause()
    fun resumeSpeaking() = ttsEngine.resume()
    fun skipNextSentence() = ttsEngine.skipNext()
    fun skipPreviousSentence() = ttsEngine.skipPrevious()
    fun seekToSentence(index: Int) = ttsEngine.seekToChunk(index)
    fun stopSpeaking() = ttsEngine.stop()

    fun exportSpeakTextToWav(
        onSuccess: (File) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val text = speakTextFlow.value.trim()
        if (text.isEmpty()) {
            onFailure("Enter text before exporting.")
            return
        }
        viewModelScope.launch {
            val exportDir = File(getApplication<Application>().cacheDir, "audio_exports")
            val outFile = File(exportDir, "voicepad_${System.currentTimeMillis()}.wav")
            val result = ttsEngine.exportToWav(text, outFile)
            result.fold(
                onSuccess = { file -> onSuccess(file) },
                onFailure = { err -> onFailure(err.localizedMessage ?: "Audio export failed.") }
            )
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { settingsRepository.updateSpeechRate(rate) }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch { settingsRepository.updateSpeechPitch(pitch) }
    }

    fun selectVoice(voiceName: String) {
        viewModelScope.launch { settingsRepository.updateSelectedVoiceName(voiceName) }
    }

    fun refreshTtsVoices() {
        ttsEngine.refreshAvailableVoices()
    }

    fun previewVoice(sampleText: String, voiceName: String) {
        viewModelScope.launch {
            settingsRepository.updateSelectedVoiceName(voiceName)
            val currentSettings = uiState.value.settings
            ttsEngine.applySettings(currentSettings.speechRate, currentSettings.speechPitch, voiceName)
            ttsEngine.speak(sampleText)
        }
    }

    fun setSttLanguageTag(languageTag: String) {
        viewModelScope.launch { settingsRepository.updateSttLanguageTag(languageTag) }
    }

    fun setAppendMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAppendMode(enabled) }
    }

    fun setAutoSpeakTranscribed(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoSpeakTranscribed(enabled) }
    }

    fun setContinuousMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateContinuousMode(enabled) }
    }

    fun startDictation(target: DictationTarget) {
        if (uiState.value.ttsState.isSpeaking) {
            ttsEngine.stop()
        }
        dictationTargetFlow.value = target
        val useContinuous = when (target) {
            DictationTarget.TRANSCRIBE_PAD -> uiState.value.settings.continuousMode
            DictationTarget.SPEAK_PAD -> false
            DictationTarget.CONVERSE_PARTNER -> false
        }
        sttEngine.startListening(
            languageTag = uiState.value.settings.sttLanguageTag,
            continuous = useContinuous
        )
    }

    fun stopDictation() {
        sttEngine.stopListening()
    }

    fun cancelDictation() {
        sttEngine.cancelListening()
    }

    fun buildSystemSpeechPromptIntent(): Intent {
        return sttEngine.buildRecognizerIntent(uiState.value.settings.sttLanguageTag)
    }

    fun onSystemSpeechPromptResult(resultText: String) {
        val cleaned = resultText.trim()
        if (cleaned.isEmpty()) return
        dictationTargetFlow.value = DictationTarget.TRANSCRIBE_PAD
        handleFinalTranscript(cleaned)
    }

    fun sendTranscriptToSpeakTab(andSpeak: Boolean = false) {
        val text = transcribedTextFlow.value.trim()
        if (text.isEmpty()) return
        speakTextFlow.value = text
        activeTabFlow.value = StudioTab.SPEAK
        if (andSpeak) {
            ttsEngine.speak(text)
            recordHistory(text, "Spoken")
        }
    }

    fun loadPhraseIntoSpeak(text: String) {
        speakTextFlow.value = text
        activeTabFlow.value = StudioTab.SPEAK
    }

    fun saveCustomPhrase(title: String, text: String, category: String, pinned: Boolean = true) {
        viewModelScope.launch {
            savedItemsRepository.addPhrase(title, text, category, pinned)
        }
    }

    fun togglePhrasePinned(item: SavedItemEntity) {
        viewModelScope.launch {
            savedItemsRepository.togglePinned(item.id, item.isPinned)
        }
    }

    fun deleteSavedItem(id: Long) {
        viewModelScope.launch {
            savedItemsRepository.deleteItem(id)
        }
    }

    fun clearTranscriptHistory() {
        viewModelScope.launch {
            savedItemsRepository.clearTranscriptHistory()
        }
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        libraryFilterFlow.value = filter
    }

    fun setLibraryQuery(query: String) {
        libraryQueryFlow.value = query
    }

    fun runAiTransform(sourceText: String, action: AiTextAction) {
        if (sourceText.isBlank()) return
        viewModelScope.launch {
            isAiTransformingFlow.value = true
            val result = aiTextRepository.transformText(sourceText, action)
            aiResultFlow.value = result
            isAiTransformingFlow.value = false
        }
    }

    fun clearAiResult() {
        aiResultFlow.value = null
    }

    fun clearErrors() {
        ttsEngine.clearError()
        sttEngine.clearError()
    }

    private fun handleFinalTranscript(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isEmpty()) return

        when (dictationTargetFlow.value) {
            DictationTarget.SPEAK_PAD -> {
                speakTextFlow.update { current -> mergeText(current, cleaned, append = true) }
                recordHistory(cleaned, "Dictated")
            }
            DictationTarget.TRANSCRIBE_PAD -> {
                val append = uiState.value.settings.appendMode
                transcribedTextFlow.update { current -> mergeText(current, cleaned, append = append) }
                recordHistory(cleaned, "Dictated")
                if (uiState.value.settings.autoSpeakTranscribed) {
                    ttsEngine.speak(cleaned)
                }
            }
            DictationTarget.CONVERSE_PARTNER -> {
                converseHeardTextFlow.value = cleaned
                conversePartnerDisplayFlow.value = cleaned
                recordHistory(cleaned, "Dictated")
            }
        }
    }

    private fun mergeText(existing: String, addition: String, append: Boolean): String {
        if (!append || existing.isBlank()) return addition
        val trimmedExisting = existing.trimEnd()
        val needsSpace = trimmedExisting.lastOrNull()?.let { !it.isWhitespace() } ?: false
        return if (needsSpace) "$trimmedExisting $addition" else "$trimmedExisting$addition"
    }

    private fun recordHistory(text: String, category: String) {
        viewModelScope.launch {
            savedItemsRepository.recordHistoryClip(text, category)
        }
    }

    override fun onCleared() {
        super.onCleared()
        PlaybackNotificationBridge.listener = null
        PlaybackNotificationBridge.syncState(
            context = getApplication(),
            isSpeaking = false,
            isPaused = false,
            subtitle = ""
        )
        ttsEngine.shutdown()
        sttEngine.destroy()
    }

    private data class WorkspacePartOne(
        val tab: StudioTab,
        val speakText: String,
        val transcribedText: String,
        val partnerDisplay: String
    )

    private data class WorkspaceSlice(
        val tab: StudioTab,
        val speakText: String,
        val transcribedText: String,
        val conversePartnerDisplay: String,
        val converseHeardText: String,
        val converseReplyDraft: String,
        val isPartnerFlipped: Boolean,
        val dictationTarget: DictationTarget
    )

    private data class LibraryAiSlice(
        val savedItems: List<SavedItemEntity>,
        val pinnedPhrases: List<SavedItemEntity>,
        val filter: LibraryFilter,
        val query: String,
        val aiResult: AiTransformResult?,
        val isAiTransforming: Boolean
    )
}
