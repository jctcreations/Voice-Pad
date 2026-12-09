package com.example.ui.screens

import android.speech.SpeechRecognizer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DictationTarget
import com.example.ui.VoicePadUiState
import com.example.ui.components.ListeningMicOrb
import com.example.ui.components.sttLanguageOptions

@Composable
fun TranscribeScreen(
    state: VoicePadUiState,
    permissionPermanentlyDenied: Boolean,
    onRequestMicPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onToggleListening: () -> Unit,
    onLaunchSystemSpeechPrompt: () -> Unit,
    onTranscriptChange: (String) -> Unit,
    onSpeakTranscriptClick: () -> Unit,
    onSendToSpeakClick: () -> Unit,
    onCopyTranscriptClick: () -> Unit,
    onShareTranscriptClick: () -> Unit,
    onSaveTranscriptClick: () -> Unit,
    onOpenAiPolishClick: () -> Unit,
    onClearTranscriptClick: () -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit,
    onToggleAppendMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onOpenLanguageSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListeningHere = state.sttState.isListening &&
        state.dictationTarget == DictationTarget.TRANSCRIBE_PAD

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TranscribeSettingsBar(
                        state = state,
                        onOpenLanguageSheet = onOpenLanguageSheet,
                        onToggleContinuousMode = onToggleContinuousMode,
                        onToggleAppendMode = onToggleAppendMode,
                        onToggleAutoSpeak = onToggleAutoSpeak
                    )
                    if (!state.hasRecordAudioPermission) {
                        MicrophonePermissionCard(
                            permanentlyDenied = permissionPermanentlyDenied,
                            onGrantClick = onRequestMicPermission,
                            onOpenSettingsClick = onOpenAppSettings
                        )
                    }
                    MicStageCard(
                        state = state,
                        isListeningHere = isListeningHere,
                        onToggleListening = onToggleListening,
                        onLaunchSystemSpeechPrompt = onLaunchSystemSpeechPrompt
                    )
                }

                Column(
                    modifier = Modifier.weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TranscriptOutputCard(
                        state = state,
                        onTranscriptChange = onTranscriptChange,
                        onSpeakTranscriptClick = onSpeakTranscriptClick,
                        onSendToSpeakClick = onSendToSpeakClick,
                        onCopyTranscriptClick = onCopyTranscriptClick,
                        onShareTranscriptClick = onShareTranscriptClick,
                        onSaveTranscriptClick = onSaveTranscriptClick,
                        onOpenAiPolishClick = onOpenAiPolishClick,
                        onClearTranscriptClick = onClearTranscriptClick
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TranscribeSettingsBar(
                    state = state,
                    onOpenLanguageSheet = onOpenLanguageSheet,
                    onToggleContinuousMode = onToggleContinuousMode,
                    onToggleAppendMode = onToggleAppendMode,
                    onToggleAutoSpeak = onToggleAutoSpeak
                )
                if (!state.hasRecordAudioPermission) {
                    MicrophonePermissionCard(
                        permanentlyDenied = permissionPermanentlyDenied,
                        onGrantClick = onRequestMicPermission,
                        onOpenSettingsClick = onOpenAppSettings
                    )
                }
                MicStageCard(
                    state = state,
                    isListeningHere = isListeningHere,
                    onToggleListening = onToggleListening,
                    onLaunchSystemSpeechPrompt = onLaunchSystemSpeechPrompt
                )
                TranscriptOutputCard(
                    state = state,
                    onTranscriptChange = onTranscriptChange,
                    onSpeakTranscriptClick = onSpeakTranscriptClick,
                    onSendToSpeakClick = onSendToSpeakClick,
                    onCopyTranscriptClick = onCopyTranscriptClick,
                    onShareTranscriptClick = onShareTranscriptClick,
                    onSaveTranscriptClick = onSaveTranscriptClick,
                    onOpenAiPolishClick = onOpenAiPolishClick,
                    onClearTranscriptClick = onClearTranscriptClick
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TranscribeSettingsBar(
    state: VoicePadUiState,
    onOpenLanguageSheet: () -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit,
    onToggleAppendMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit
) {
    val activeLangLabel = remember(state.settings.sttLanguageTag) {
        sttLanguageOptions.firstOrNull { it.tag == state.settings.sttLanguageTag }?.label
            ?: state.settings.sttLanguageTag
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssistChip(
            onClick = onOpenLanguageSheet,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("stt_language_button"),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            label = {
                Text(
                    text = activeLangLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )

        FilterChip(
            selected = state.settings.continuousMode,
            onClick = { onToggleContinuousMode(!state.settings.continuousMode) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("continuous_mode_chip"),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.AllInclusive,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(stringResource(R.string.label_continuous_mode)) }
        )

        FilterChip(
            selected = state.settings.appendMode,
            onClick = { onToggleAppendMode(!state.settings.appendMode) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("append_mode_chip"),
            label = { Text(stringResource(R.string.label_append_mode)) }
        )

        FilterChip(
            selected = state.settings.autoSpeakTranscribed,
            onClick = { onToggleAutoSpeak(!state.settings.autoSpeakTranscribed) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("auto_speak_chip"),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(stringResource(R.string.label_auto_speak)) }
        )
    }
}

@Composable
private fun MicrophonePermissionCard(
    permanentlyDenied: Boolean,
    onGrantClick: () -> Unit,
    onOpenSettingsClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = stringResource(R.string.mic_permission_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = stringResource(R.string.mic_permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (permanentlyDenied) {
                    Button(
                        onClick = onOpenSettingsClick,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Text(stringResource(R.string.mic_permission_settings))
                    }
                } else {
                    Button(
                        onClick = onGrantClick,
                        modifier = Modifier.testTag("grant_mic_button")
                    ) {
                        Text(stringResource(R.string.mic_permission_grant))
                    }
                }
            }
        }
    }
}

@Composable
private fun MicStageCard(
    state: VoicePadUiState,
    isListeningHere: Boolean,
    onToggleListening: () -> Unit,
    onLaunchSystemSpeechPrompt: () -> Unit
) {
    val stt = state.sttState
    val statusHeadline = when {
        !stt.isServiceAvailable -> stringResource(R.string.stt_unavailable_note)
        isListeningHere && stt.isContinuousActive -> stringResource(R.string.transcribe_listening_continuous)
        isListeningHere -> stringResource(R.string.transcribe_listening)
        stt.isProcessing -> stringResource(R.string.transcribe_processing)
        else -> stringResource(R.string.transcribe_ready)
    }

    val errorMessage = when (val code = stt.errorCode) {
        null -> null
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> stringResource(R.string.stt_error_no_match)
        SpeechRecognizer.ERROR_AUDIO -> stringResource(R.string.stt_error_audio)
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> stringResource(R.string.stt_error_network)
        else -> stringResource(R.string.stt_error_generic, code)
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (isListeningHere) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                            },
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ListeningMicOrb(
                isListening = isListeningHere,
                isProcessing = stt.isProcessing,
                rmsLevel = stt.rmsDb,
                enabled = stt.isServiceAvailable,
                contentDescriptionText = if (isListeningHere) {
                    stringResource(R.string.action_stop_listening)
                } else {
                    stringResource(R.string.action_start_listening)
                },
                onClick = onToggleListening
            )

            Text(
                text = statusHeadline,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = if (isListeningHere) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )

            AnimatedVisibility(visible = stt.partialTranscript.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stt.partialTranscript,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            if (!stt.isServiceAvailable) {
                OutlinedButton(
                    onClick = onLaunchSystemSpeechPrompt,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("system_voice_prompt_button")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_use_system_dialog))
                }
            }
        }
    }
}

@Composable
private fun TranscriptOutputCard(
    state: VoicePadUiState,
    onTranscriptChange: (String) -> Unit,
    onSpeakTranscriptClick: () -> Unit,
    onSendToSpeakClick: () -> Unit,
    onCopyTranscriptClick: () -> Unit,
    onShareTranscriptClick: () -> Unit,
    onSaveTranscriptClick: () -> Unit,
    onOpenAiPolishClick: () -> Unit,
    onClearTranscriptClick: () -> Unit
) {
    val transcript = state.transcribedText
    val wordCount = remember(transcript) {
        val trimmed = transcript.trim()
        if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.label_words_chars, wordCount, transcript.length),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSaveTranscriptClick,
                        enabled = transcript.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_transcript_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = stringResource(R.string.action_save_to_library)
                        )
                    }
                    IconButton(
                        onClick = onCopyTranscriptClick,
                        enabled = transcript.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("copy_transcript_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy)
                        )
                    }
                    IconButton(
                        onClick = onShareTranscriptClick,
                        enabled = transcript.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("share_transcript_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.action_share)
                        )
                    }
                    if (transcript.isNotEmpty()) {
                        IconButton(
                            onClick = onClearTranscriptClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_transcript_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.action_clear)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = transcript,
                onValueChange = onTranscriptChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .testTag("transcript_text_output"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.transcribe_placeholder),
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.secondary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onOpenAiPolishClick,
                    enabled = transcript.isNotBlank(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("transcribe_polish_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.action_ai_polish)) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onSpeakTranscriptClick,
                    enabled = transcript.isNotBlank() && state.ttsState.isReady,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("speak_transcript_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_speak_transcript),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TextButton(
                    onClick = onSendToSpeakClick,
                    enabled = transcript.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("send_to_speak_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_send_to_speak),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
