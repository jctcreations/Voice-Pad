package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DictationTarget
import com.example.ui.VoicePadUiState

@Composable
fun ConversationScreen(
    state: VoicePadUiState,
    onToggleFlip: () -> Unit,
    onListenToPartner: () -> Unit,
    onReplyDraftChange: (String) -> Unit,
    onSpeakReply: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isListeningPartner = state.sttState.isListening &&
        state.dictationTarget == DictationTarget.CONVERSE_PARTNER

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
                PartnerDisplayCard(
                    displayText = state.conversePartnerDisplay,
                    partialText = if (isListeningPartner) state.sttState.partialTranscript else "",
                    isFlipped = state.isPartnerFlipped,
                    onToggleFlip = onToggleFlip,
                    modifier = Modifier.weight(1f)
                )
                YourControlCard(
                    state = state,
                    isListeningPartner = isListeningPartner,
                    onListenToPartner = onListenToPartner,
                    onReplyDraftChange = onReplyDraftChange,
                    onSpeakReply = onSpeakReply,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PartnerDisplayCard(
                    displayText = state.conversePartnerDisplay,
                    partialText = if (isListeningPartner) state.sttState.partialTranscript else "",
                    isFlipped = state.isPartnerFlipped,
                    onToggleFlip = onToggleFlip,
                    modifier = Modifier.fillMaxWidth()
                )
                YourControlCard(
                    state = state,
                    isListeningPartner = isListeningPartner,
                    onListenToPartner = onListenToPartner,
                    onReplyDraftChange = onReplyDraftChange,
                    onSpeakReply = onSpeakReply,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PartnerDisplayCard(
    displayText: String,
    partialText: String,
    isFlipped: Boolean,
    onToggleFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shownText = partialText.ifBlank { displayText }

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.converse_partner_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                FilterChip(
                    selected = isFlipped,
                    onClick = onToggleFlip,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("converse_flip_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.converse_flip_screen)) }
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .graphicsLayer { rotationZ = if (isFlipped) 180f else 0f }
                    .testTag("converse_partner_display")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = shownText.ifBlank { stringResource(R.string.converse_partner_placeholder) },
                        style = if (shownText.isBlank()) {
                            MaterialTheme.typography.bodyLarge
                        } else {
                            MaterialTheme.typography.headlineMedium
                        },
                        color = if (shownText.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun YourControlCard(
    state: VoicePadUiState,
    isListeningPartner: Boolean,
    onListenToPartner: () -> Unit,
    onReplyDraftChange: (String) -> Unit,
    onSpeakReply: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.converse_you_label),
                    style = MaterialTheme.typography.titleMedium
                )

                FilledTonalButton(
                    onClick = onListenToPartner,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("converse_listen_button")
                ) {
                    Icon(
                        imageVector = if (isListeningPartner) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isListeningPartner) {
                            stringResource(R.string.converse_stop_listening)
                        } else {
                            stringResource(R.string.converse_listen_partner)
                        }
                    )
                }
            }

            OutlinedTextField(
                value = state.converseReplyDraft,
                onValueChange = onReplyDraftChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("converse_reply_input"),
                placeholder = { Text(stringResource(R.string.converse_reply_hint)) },
                maxLines = 3,
                shape = MaterialTheme.shapes.medium
            )

            Button(
                onClick = { onSpeakReply(state.converseReplyDraft) },
                enabled = state.converseReplyDraft.isNotBlank() && state.ttsState.isReady,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("converse_speak_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_speak))
            }

            if (state.pinnedPhrases.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.converse_quick_replies),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.pinnedPhrases.forEach { phrase ->
                        AssistChip(
                            onClick = { onSpeakReply(phrase.text) },
                            enabled = state.ttsState.isReady,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            label = { Text(phrase.title) }
                        )
                    }
                }
            }
        }
    }
}
