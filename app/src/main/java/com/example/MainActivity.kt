package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.DictationTarget
import com.example.ui.StudioTab
import com.example.ui.VoicePadViewModel
import com.example.ui.components.AiPolishSheet
import com.example.ui.components.SttLanguageSheet
import com.example.ui.components.VoiceSelectorSheet
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.PhrasesScreen
import com.example.ui.screens.SpeakScreen
import com.example.ui.screens.TranscribeScreen
import com.example.ui.theme.VoicePadTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var incomingSharedTextState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingSharedTextState.value = extractSharedText(intent)

        setContent {
            VoicePadTheme {
                VoicePadApp(
                    incomingSharedText = incomingSharedTextState.value,
                    onConsumeIncomingSharedText = { incomingSharedTextState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingSharedTextState.value = extractSharedText(intent)
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            else -> null
        }?.trim()?.takeIf { it.isNotEmpty() }
    }
}

private enum class AiSheetTarget {
    SPEAK,
    TRANSCRIBE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicePadApp(
    viewModel: VoicePadViewModel = viewModel(),
    incomingSharedText: String? = null,
    onConsumeIncomingSharedText: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showVoiceSheet by remember { mutableStateOf(false) }
    var showSttLanguageSheet by remember { mutableStateOf(false) }
    var aiSheetTarget by remember { mutableStateOf<AiSheetTarget?>(null) }
    var pendingDictationTarget by remember { mutableStateOf<DictationTarget?>(null) }
    var permissionPermanentlyDenied by remember { mutableStateOf(false) }
    var askedNotificationPermission by remember { mutableStateOf(false) }

    val sharedLoadedMsg = stringResource(R.string.shared_text_loaded)
    LaunchedEffect(incomingSharedText) {
        if (!incomingSharedText.isNullOrBlank()) {
            viewModel.handleIncomingSharedText(incomingSharedText)
            onConsumeIncomingSharedText()
            snackbarHostState.showSnackbar(sharedLoadedMsg)
        }
    }

    fun checkMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        viewModel.updatePermissionGranted(checkMicPermission())
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = checkMicPermission()
                viewModel.updatePermissionGranted(granted)
                if (granted) {
                    permissionPermanentlyDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationPermission) {
            askedNotificationPermission = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updatePermissionGranted(granted)
        if (granted) {
            permissionPermanentlyDenied = false
            pendingDictationTarget?.let { target ->
                viewModel.startDictation(target)
            }
            pendingDictationTarget = null
        } else {
            pendingDictationTarget = null
            val activity = context as? Activity
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.RECORD_AUDIO
                )
            } ?: true
            permissionPermanentlyDenied = !shouldShowRationale
        }
    }

    val systemSpeechPromptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull().orEmpty()
            if (best.isNotBlank()) {
                viewModel.onSystemSpeechPromptResult(best)
            }
        }
    }

    fun requestOrStartDictation(target: DictationTarget) {
        if (uiState.sttState.isListening) {
            viewModel.stopDictation()
            return
        }
        if (checkMicPermission()) {
            viewModel.updatePermissionGranted(true)
            viewModel.startDictation(target)
        } else {
            pendingDictationTarget = target
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(uiState.ttsState.errorMessage) {
        val error = uiState.ttsState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(error)
        viewModel.clearErrors()
    }

    BackHandler(enabled = uiState.activeTab != StudioTab.SPEAK) {
        viewModel.selectTab(StudioTab.SPEAK)
    }

    val copiedMsg = stringResource(R.string.copied_feedback)
    val pastedMsg = stringResource(R.string.pasted_feedback)
    val emptyClipMsg = stringResource(R.string.clipboard_empty)
    val savedMsg = stringResource(R.string.saved_to_library)
    val exportSuccessMsg = stringResource(R.string.export_wav_success)
    val voicePreviewSample = stringResource(R.string.voice_preview_sample)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = stringResource(tabLabelRes(tab))
                                    )
                                },
                                label = { Text(stringResource(tabLabelRes(tab))) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(top = 8.dp)
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = stringResource(tabLabelRes(tab))
                                    )
                                },
                                label = { Text(stringResource(tabLabelRes(tab))) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = uiState.activeTab,
                        label = "studio_tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            StudioTab.SPEAK -> {
                                SpeakScreen(
                                    state = uiState,
                                    onTextChange = viewModel::updateSpeakText,
                                    onSpeakClick = {
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.speakCurrentText()
                                    },
                                    onPauseClick = viewModel::pauseSpeaking,
                                    onResumeClick = viewModel::resumeSpeaking,
                                    onStopClick = viewModel::stopSpeaking,
                                    onSkipPrevious = viewModel::skipPreviousSentence,
                                    onSkipNext = viewModel::skipNextSentence,
                                    onSeekSentence = viewModel::seekToSentence,
                                    onPasteClick = {
                                        val pasted = clipboardManager.getText()?.text.orEmpty()
                                        if (pasted.isNotBlank()) {
                                            viewModel.appendToSpeakText(pasted)
                                            scope.launch { snackbarHostState.showSnackbar(pastedMsg) }
                                        } else {
                                            scope.launch { snackbarHostState.showSnackbar(emptyClipMsg) }
                                        }
                                    },
                                    onClearClick = { viewModel.updateSpeakText("") },
                                    onInlineDictateClick = {
                                        requestOrStartDictation(DictationTarget.SPEAK_PAD)
                                    },
                                    onSaveToLibraryClick = {
                                        val text = uiState.speakText.trim()
                                        if (text.isNotEmpty()) {
                                            viewModel.saveCustomPhrase(
                                                title = text.take(28),
                                                text = text,
                                                category = "Saved Speak"
                                            )
                                            scope.launch { snackbarHostState.showSnackbar(savedMsg) }
                                        }
                                    },
                                    onExportWavClick = {
                                        viewModel.exportSpeakTextToWav(
                                            onSuccess = { wavFile ->
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    wavFile
                                                )
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "audio/wav"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(shareIntent, exportSuccessMsg)
                                                )
                                            },
                                            onFailure = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    },
                                    onOpenAiPolishClick = {
                                        viewModel.clearAiResult()
                                        aiSheetTarget = AiSheetTarget.SPEAK
                                    },
                                    onSpeechRateChange = viewModel::setSpeechRate,
                                    onSpeechPitchChange = viewModel::setSpeechPitch,
                                    onOpenVoiceSheet = {
                                        viewModel.refreshTtsVoices()
                                        showVoiceSheet = true
                                    }
                                )
                            }

                            StudioTab.TRANSCRIBE -> {
                                TranscribeScreen(
                                    state = uiState,
                                    permissionPermanentlyDenied = permissionPermanentlyDenied,
                                    onRequestMicPermission = {
                                        pendingDictationTarget = DictationTarget.TRANSCRIBE_PAD
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    onOpenAppSettings = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        context.startActivity(intent)
                                    },
                                    onToggleListening = {
                                        requestOrStartDictation(DictationTarget.TRANSCRIBE_PAD)
                                    },
                                    onLaunchSystemSpeechPrompt = {
                                        runCatching {
                                            systemSpeechPromptLauncher.launch(
                                                viewModel.buildSystemSpeechPromptIntent()
                                            )
                                        }.onFailure {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "No system speech prompt app available."
                                                )
                                            }
                                        }
                                    },
                                    onTranscriptChange = viewModel::updateTranscribedText,
                                    onSpeakTranscriptClick = {
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.speakCustomText(uiState.transcribedText)
                                    },
                                    onSendToSpeakClick = {
                                        viewModel.sendTranscriptToSpeakTab(andSpeak = false)
                                    },
                                    onCopyTranscriptClick = {
                                        val text = uiState.transcribedText.trim()
                                        if (text.isNotEmpty()) {
                                            clipboardManager.setText(AnnotatedString(text))
                                            scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                                        }
                                    },
                                    onShareTranscriptClick = {
                                        val text = uiState.transcribedText.trim()
                                        if (text.isNotEmpty()) {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                putExtra(Intent.EXTRA_TEXT, text)
                                                type = "text/plain"
                                            }
                                            context.startActivity(
                                                Intent.createChooser(sendIntent, null)
                                            )
                                        }
                                    },
                                    onSaveTranscriptClick = {
                                        val text = uiState.transcribedText.trim()
                                        if (text.isNotEmpty()) {
                                            viewModel.saveCustomPhrase(
                                                title = text.take(28),
                                                text = text,
                                                category = "Transcript"
                                            )
                                            scope.launch { snackbarHostState.showSnackbar(savedMsg) }
                                        }
                                    },
                                    onOpenAiPolishClick = {
                                        viewModel.clearAiResult()
                                        aiSheetTarget = AiSheetTarget.TRANSCRIBE
                                    },
                                    onClearTranscriptClick = { viewModel.updateTranscribedText("") },
                                    onToggleContinuousMode = viewModel::setContinuousMode,
                                    onToggleAppendMode = viewModel::setAppendMode,
                                    onToggleAutoSpeak = viewModel::setAutoSpeakTranscribed,
                                    onOpenLanguageSheet = { showSttLanguageSheet = true }
                                )
                            }

                            StudioTab.CONVERSE -> {
                                ConversationScreen(
                                    state = uiState,
                                    onToggleFlip = viewModel::togglePartnerFlip,
                                    onListenToPartner = {
                                        requestOrStartDictation(DictationTarget.CONVERSE_PARTNER)
                                    },
                                    onReplyDraftChange = viewModel::updateConverseReplyDraft,
                                    onSpeakReply = { reply ->
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.speakConverseReply(reply)
                                    }
                                )
                            }

                            StudioTab.PHRASES -> {
                                PhrasesScreen(
                                    state = uiState,
                                    onFilterChange = viewModel::setLibraryFilter,
                                    onQueryChange = viewModel::setLibraryQuery,
                                    onAddCustomPhrase = viewModel::saveCustomPhrase,
                                    onTogglePin = viewModel::togglePhrasePinned,
                                    onDeleteItem = viewModel::deleteSavedItem,
                                    onClearHistory = viewModel::clearTranscriptHistory,
                                    onReplayText = { text ->
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.speakCustomText(text)
                                    },
                                    onLoadIntoSpeak = viewModel::loadPhraseIntoSpeak
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVoiceSheet) {
        VoiceSelectorSheet(
            voices = uiState.ttsState.availableVoices,
            selectedVoiceName = uiState.settings.selectedVoiceName,
            onSelectVoice = viewModel::selectVoice,
            onPreviewVoice = { voiceName ->
                viewModel.previewVoice(voicePreviewSample, voiceName)
            },
            onOpenSystemTtsSettings = {
                runCatching {
                    context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                }.onFailure {
                    scope.launch {
                        snackbarHostState.showSnackbar("System TTS settings unavailable on this device.")
                    }
                }
            },
            onDismiss = { showVoiceSheet = false }
        )
    }

    if (showSttLanguageSheet) {
        SttLanguageSheet(
            selectedLanguageTag = uiState.settings.sttLanguageTag,
            onSelectLanguage = viewModel::setSttLanguageTag,
            onDismiss = { showSttLanguageSheet = false }
        )
    }

    val currentAiTarget = aiSheetTarget
    if (currentAiTarget != null) {
        val sourceText = when (currentAiTarget) {
            AiSheetTarget.SPEAK -> uiState.speakText
            AiSheetTarget.TRANSCRIBE -> uiState.transcribedText
        }
        AiPolishSheet(
            sourceText = sourceText,
            result = uiState.aiTransformResult,
            isProcessing = uiState.isAiTransforming,
            onRunAction = { action -> viewModel.runAiTransform(sourceText, action) },
            onApplyText = { transformed ->
                when (currentAiTarget) {
                    AiSheetTarget.SPEAK -> viewModel.updateSpeakText(transformed)
                    AiSheetTarget.TRANSCRIBE -> viewModel.updateTranscribedText(transformed)
                }
            },
            onSpeakText = { transformed ->
                ensureNotificationPermissionIfNeeded()
                viewModel.speakCustomText(transformed, recordHistory = false)
            },
            onDismiss = {
                viewModel.clearAiResult()
                aiSheetTarget = null
            }
        )
    }
}

private fun tabIcon(tab: StudioTab, selected: Boolean) = when (tab) {
    StudioTab.SPEAK -> if (selected) Icons.Filled.RecordVoiceOver else Icons.Outlined.RecordVoiceOver
    StudioTab.TRANSCRIBE -> if (selected) Icons.Filled.Mic else Icons.Outlined.Mic
    StudioTab.CONVERSE -> if (selected) Icons.Filled.Forum else Icons.Outlined.Forum
    StudioTab.PHRASES -> if (selected) Icons.AutoMirrored.Filled.LibraryBooks else Icons.AutoMirrored.Outlined.LibraryBooks
}

private fun tabLabelRes(tab: StudioTab): Int = when (tab) {
    StudioTab.SPEAK -> R.string.tab_speak
    StudioTab.TRANSCRIBE -> R.string.tab_transcribe
    StudioTab.CONVERSE -> R.string.tab_converse
    StudioTab.PHRASES -> R.string.tab_phrases
}
