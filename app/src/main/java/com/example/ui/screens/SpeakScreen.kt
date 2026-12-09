package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DictationTarget
import com.example.ui.VoicePadUiState
import com.example.ui.components.SpeakingWaveformBar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SpeakScreen(
    state: VoicePadUiState,
    onTextChange: (String) -> Unit,
    onSpeakClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onStopClick: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekSentence: (Int) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onInlineDictateClick: () -> Unit,
    onSaveToLibraryClick: () -> Unit,
    onExportWavClick: () -> Unit,
    onOpenAiPolishClick: () -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onOpenVoiceSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDictatingIntoSpeak = state.sttState.isListening &&
        state.dictationTarget == DictationTarget.SPEAK_PAD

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
                    modifier = Modifier.weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StatusAndVoiceBar(
                        state = state,
                        onOpenVoiceSheet = onOpenVoiceSheet
                    )
                    SpeakEditorCard(
                        state = state,
                        isDictatingIntoSpeak = isDictatingIntoSpeak,
                        onTextChange = onTextChange,
                        onPasteClick = onPasteClick,
                        onClearClick = onClearClick,
                        onInlineDictateClick = onInlineDictateClick,
                        onSaveToLibraryClick = onSaveToLibraryClick,
                        onExportWavClick = onExportWavClick,
                        onOpenAiPolishClick = onOpenAiPolishClick
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PlaybackTransportCard(
                        state = state,
                        onSpeakClick = onSpeakClick,
                        onPauseClick = onPauseClick,
                        onResumeClick = onResumeClick,
                        onStopClick = onStopClick,
                        onSkipPrevious = onSkipPrevious,
                        onSkipNext = onSkipNext,
                        onSeekSentence = onSeekSentence
                    )
                    VoiceTuningCard(
                        speechRate = state.settings.speechRate,
                        speechPitch = state.settings.speechPitch,
                        onSpeechRateChange = onSpeechRateChange,
                        onSpeechPitchChange = onSpeechPitchChange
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
                StatusAndVoiceBar(
                    state = state,
                    onOpenVoiceSheet = onOpenVoiceSheet
                )
                SpeakEditorCard(
                    state = state,
                    isDictatingIntoSpeak = isDictatingIntoSpeak,
                    onTextChange = onTextChange,
                    onPasteClick = onPasteClick,
                    onClearClick = onClearClick,
                    onInlineDictateClick = onInlineDictateClick,
                    onSaveToLibraryClick = onSaveToLibraryClick,
                    onExportWavClick = onExportWavClick,
                    onOpenAiPolishClick = onOpenAiPolishClick
                )
                PlaybackTransportCard(
                    state = state,
                    onSpeakClick = onSpeakClick,
                    onPauseClick = onPauseClick,
                    onResumeClick = onResumeClick,
                    onStopClick = onStopClick,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onSeekSentence = onSeekSentence
                )
                VoiceTuningCard(
                    speechRate = state.settings.speechRate,
                    speechPitch = state.settings.speechPitch,
                    onSpeechRateChange = onSpeechRateChange,
                    onSpeechPitchChange = onSpeechPitchChange
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun StatusAndVoiceBar(
    state: VoicePadUiState,
    onOpenVoiceSheet: () -> Unit
) {
    val tts = state.ttsState
    val statusText = when {
        tts.isUnavailable -> stringResource(R.string.tts_status_unavailable)
        tts.isSpeaking -> stringResource(R.string.tts_status_speaking)
        tts.isPaused -> stringResource(R.string.tts_status_paused)
        tts.isReady -> stringResource(R.string.tts_status_ready)
        else -> stringResource(R.string.tts_status_initializing)
    }
    val voiceLabel = tts.activeVoiceDisplayLabel
        .ifBlank { tts.activeLanguageLabel }
        .ifBlank { stringResource(R.string.label_default_voice) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = when {
                tts.isSpeaking -> MaterialTheme.colorScheme.primaryContainer
                tts.isPaused -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            shape = MaterialTheme.shapes.small
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (tts.isSpeaking) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        AssistChip(
            onClick = onOpenVoiceSheet,
            enabled = tts.isReady,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("select_voice_button"),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            label = {
                Text(
                    text = voiceLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 150.dp)
                )
            }
        )
    }
}

@Composable
private fun SpeakEditorCard(
    state: VoicePadUiState,
    isDictatingIntoSpeak: Boolean,
    onTextChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onInlineDictateClick: () -> Unit,
    onSaveToLibraryClick: () -> Unit,
    onExportWavClick: () -> Unit,
    onOpenAiPolishClick: () -> Unit
) {
    val text = state.speakText
    val wordCount = remember(text) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.label_words_chars, wordCount, text.length),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FilterChip(
                        selected = isDictatingIntoSpeak,
                        onClick = onInlineDictateClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inline_dictate_button"),
                        leadingIcon = {
                            Icon(
                                imageVector = if (isDictatingIntoSpeak) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (isDictatingIntoSpeak) {
                                    stringResource(R.string.action_stop)
                                } else {
                                    stringResource(R.string.action_dictate_into)
                                }
                            )
                        }
                    )

                    IconButton(
                        onClick = onPasteClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("paste_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = stringResource(R.string.action_paste)
                        )
                    }

                    if (text.isNotEmpty()) {
                        IconButton(
                            onClick = onClearClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_speak_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.action_clear)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isDictatingIntoSpeak && state.sttState.partialTranscript.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = state.sttState.partialTranscript,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .testTag("speak_text_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.speak_placeholder),
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onOpenAiPolishClick,
                    enabled = text.isNotBlank(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("speak_polish_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.action_ai_polish)) }
                )

                AssistChip(
                    onClick = onSaveToLibraryClick,
                    enabled = text.isNotBlank(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_speak_phrase_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.action_save_to_library)) }
                )

                AssistChip(
                    onClick = onExportWavClick,
                    enabled = text.isNotBlank() && state.ttsState.isReady && !state.ttsState.isExporting,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("export_wav_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (state.ttsState.isExporting) {
                                stringResource(R.string.action_exporting)
                            } else {
                                stringResource(R.string.action_export_wav)
                            }
                        )
                    }
                )
            }

            AnimatedVisibility(visible = state.ttsState.isSpeaking && state.ttsState.spokenRange != null) {
                val range = state.ttsState.spokenRange
                if (range != null && text.isNotEmpty()) {
                    val safeStart = range.first.coerceIn(0, text.length)
                    val safeEnd = (range.last + 1).coerceIn(safeStart, text.length)
                    val highlightColor = MaterialTheme.colorScheme.primaryContainer
                    val highlightTextColor = MaterialTheme.colorScheme.onPrimaryContainer

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.speak_read_along),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = buildAnnotatedString {
                                    append(text.substring(0, safeStart))
                                    withStyle(
                                        SpanStyle(
                                            background = highlightColor,
                                            color = highlightTextColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append(text.substring(safeStart, safeEnd))
                                    }
                                    append(text.substring(safeEnd))
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            if (text.isBlank() && state.pinnedPhrases.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.quick_presets_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.pinnedPhrases.take(4).forEach { phrase ->
                        AssistChip(
                            onClick = { onTextChange(phrase.text) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            label = { Text(phrase.title) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackTransportCard(
    state: VoicePadUiState,
    onSpeakClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onStopClick: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekSentence: (Int) -> Unit
) {
    val tts = state.ttsState
    val isActiveSession = tts.isSpeaking || tts.isPaused

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AnimatedVisibility(visible = isActiveSession) {
            ElevatedCard(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tts.totalChunks > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.label_sentence_progress,
                                    tts.currentChunkIndex + 1,
                                    tts.totalChunks
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${((tts.currentChunkIndex + 1) * 100) / tts.totalChunks}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Slider(
                            value = tts.currentChunkIndex.toFloat(),
                            onValueChange = { onSeekSentence(it.roundToInt()) },
                            valueRange = 0f..(tts.totalChunks - 1).coerceAtLeast(1).toFloat(),
                            steps = (tts.totalChunks - 2).coerceAtLeast(0),
                            modifier = Modifier.testTag("sentence_scrubber_slider")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = onSkipPrevious,
                            enabled = tts.currentChunkIndex > 0,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("skip_prev_button")
                        ) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.action_previous_sentence)
                            )
                        }

                        Button(
                            onClick = { if (tts.isSpeaking) onPauseClick() else onResumeClick() },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pause_resume_button")
                        ) {
                            Icon(
                                imageVector = if (tts.isSpeaking) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (tts.isSpeaking) {
                                    stringResource(R.string.action_pause)
                                } else {
                                    stringResource(R.string.action_resume)
                                }
                            )
                        }

                        FilledTonalIconButton(
                            onClick = onSkipNext,
                            enabled = tts.totalChunks > 1 && tts.currentChunkIndex < tts.totalChunks - 1,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("skip_next_button")
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.action_next_sentence)
                            )
                        }

                        OutlinedButton(
                            onClick = onStopClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("stop_playback_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                        }
                    }
                }
            }
        }

        if (!isActiveSession) {
            Button(
                onClick = onSpeakClick,
                enabled = tts.isReady && state.speakText.isNotBlank(),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("speak_toggle_button")
            ) {
                SpeakingWaveformBar(
                    isSpeaking = false,
                    barColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .width(34.dp)
                        .height(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_speak),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun VoiceTuningCard(
    speechRate: Float,
    speechPitch: Float,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit
) {
    ElevatedCard(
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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_speech_rate),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.2fx", speechRate),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Slider(
                value = speechRate,
                onValueChange = { raw ->
                    val stepped = (raw * 20f).roundToInt() / 20f
                    onSpeechRateChange(stepped)
                },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("speech_rate_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { preset ->
                    val isSelected = kotlin.math.abs(speechRate - preset) < 0.04f
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSpeechRateChange(preset) },
                        modifier = Modifier.weight(1f),
                        label = {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${preset}x",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.label_speech_pitch),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "%.2fx", speechPitch),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (kotlin.math.abs(speechPitch - 1.0f) >= 0.05f) {
                        TextButton(
                            onClick = { onSpeechPitchChange(1.0f) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset pitch",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Slider(
                value = speechPitch,
                onValueChange = { raw ->
                    val stepped = (raw * 20f).roundToInt() / 20f
                    onSpeechPitchChange(stepped)
                },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.secondary,
                    activeTrackColor = MaterialTheme.colorScheme.secondary
                ),
                modifier = Modifier.testTag("speech_pitch_slider")
            )
        }
    }
}
