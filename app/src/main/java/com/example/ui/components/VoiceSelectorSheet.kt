package com.example.ui.components

import android.speech.tts.Voice
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.speech.VoiceOption

data class SttLanguageOption(
    val tag: String,
    val label: String
)

val sttLanguageOptions = listOf(
    SttLanguageOption("", "System Default"),
    SttLanguageOption("en-US", "English (United States)"),
    SttLanguageOption("en-GB", "English (United Kingdom)"),
    SttLanguageOption("es-ES", "Spanish (Spain)"),
    SttLanguageOption("es-MX", "Spanish (Mexico)"),
    SttLanguageOption("fr-FR", "French (France)"),
    SttLanguageOption("de-DE", "German (Germany)"),
    SttLanguageOption("it-IT", "Italian (Italy)"),
    SttLanguageOption("pt-BR", "Portuguese (Brazil)"),
    SttLanguageOption("ja-JP", "Japanese"),
    SttLanguageOption("ko-KR", "Korean"),
    SttLanguageOption("zh-CN", "Chinese (Simplified)"),
    SttLanguageOption("hi-IN", "Hindi (India)"),
    SttLanguageOption("ar-SA", "Arabic")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSelectorSheet(
    voices: List<VoiceOption>,
    selectedVoiceName: String,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: (String) -> Unit,
    onOpenSystemTtsSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var offlineOnly by remember { mutableStateOf(false) }

    val filteredVoices = remember(voices, query, offlineOnly) {
        val q = query.trim().lowercase()
        voices.filter { voice ->
            val matchesOffline = !offlineOnly || !voice.requiresNetwork
            val matchesQuery = q.isEmpty() ||
                voice.friendlyLabel.lowercase().contains(q) ||
                voice.displayLanguage.lowercase().contains(q) ||
                voice.name.lowercase().contains(q) ||
                voice.localeTag.lowercase().contains(q)
            matchesOffline && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.voice_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onOpenSystemTtsSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("system_tts_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.voice_system_settings))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_filter_input"),
                placeholder = { Text(stringResource(R.string.voice_search_hint)) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !offlineOnly,
                    onClick = { offlineOnly = false },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    label = { Text(stringResource(R.string.voice_filter_all)) }
                )
                FilterChip(
                    selected = offlineOnly,
                    onClick = { offlineOnly = true },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.OfflineBolt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.voice_filter_offline)) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "default_system_voice") {
                    VoiceOptionRow(
                        title = stringResource(R.string.label_default_voice),
                        subtitle = "Follows device language settings",
                        requiresNetwork = false,
                        isHd = false,
                        isSelected = selectedVoiceName.isBlank(),
                        onSelect = {
                            onSelectVoice("")
                            onDismiss()
                        },
                        onPreview = { onPreviewVoice("") }
                    )
                }

                if (filteredVoices.isEmpty()) {
                    item(key = "no_voices") {
                        Text(
                            text = stringResource(R.string.voice_empty_filter),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp, horizontal = 8.dp)
                        )
                    }
                } else {
                    items(filteredVoices, key = { it.name }) { voice ->
                        VoiceOptionRow(
                            title = voice.friendlyLabel,
                            subtitle = voice.name,
                            requiresNetwork = voice.requiresNetwork,
                            isHd = voice.quality >= Voice.QUALITY_HIGH,
                            isSelected = voice.name == selectedVoiceName,
                            onSelect = {
                                onSelectVoice(voice.name)
                                onDismiss()
                            },
                            onPreview = { onPreviewVoice(voice.name) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceOptionRow(
    title: String,
    subtitle: String,
    requiresNetwork: Boolean,
    isHd: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isHd) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = stringResource(R.string.voice_quality_hd),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = if (requiresNetwork) Icons.Rounded.CloudQueue else Icons.Rounded.OfflineBolt,
                        contentDescription = if (requiresNetwork) {
                            stringResource(R.string.voice_network_badge)
                        } else {
                            stringResource(R.string.voice_offline_badge)
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onPreview,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.action_preview_voice)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SttLanguageSheet(
    selectedLanguageTag: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.label_recognition_language),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            ) {
                items(sttLanguageOptions, key = { it.tag }) { option ->
                    val isSelected = option.tag == selectedLanguageTag
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                onSelectLanguage(option.tag)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (option.tag.isNotEmpty()) {
                                Text(
                                    text = option.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}
