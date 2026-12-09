package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voicePadDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "voicepad_preferences"
)

data class VoiceSettings(
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val selectedVoiceName: String = "",
    val sttLanguageTag: String = "",
    val appendMode: Boolean = true,
    val autoSpeakTranscribed: Boolean = false,
    val continuousMode: Boolean = false
)

class SpeechSettingsRepository(private val context: Context) {

    private object Keys {
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val STT_LANGUAGE_TAG = stringPreferencesKey("stt_language_tag")
        val APPEND_MODE = booleanPreferencesKey("append_mode")
        val AUTO_SPEAK_TRANSCRIBED = booleanPreferencesKey("auto_speak_transcribed")
        val CONTINUOUS_MODE = booleanPreferencesKey("continuous_mode")
    }

    val settingsFlow: Flow<VoiceSettings> = context.voicePadDataStore.data.map { prefs ->
        VoiceSettings(
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 2.0f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 1.0f).coerceIn(0.5f, 2.0f),
            selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME] ?: "",
            sttLanguageTag = prefs[Keys.STT_LANGUAGE_TAG] ?: "",
            appendMode = prefs[Keys.APPEND_MODE] ?: true,
            autoSpeakTranscribed = prefs[Keys.AUTO_SPEAK_TRANSCRIBED] ?: false,
            continuousMode = prefs[Keys.CONTINUOUS_MODE] ?: false
        )
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.voicePadDataStore.edit { prefs ->
            prefs[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun updateSpeechPitch(pitch: Float) {
        context.voicePadDataStore.edit { prefs ->
            prefs[Keys.SPEECH_PITCH] = pitch.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun updateSelectedVoiceName(voiceName: String) {
        context.voicePadDataStore.edit { prefs ->
            prefs[Keys.SELECTED_VOICE_NAME] = voiceName
        }
    }

    suspend fun updateSttLanguageTag(languageTag: String) {
        context.voicePadDataStore.edit { prefs ->
            prefs[Keys.STT_LANGUAGE_TAG] = languageTag
        }
    }

    suspend fun updateAppendMode(enabled: Boolean) {
        context.voicePadDataStore.edit { prefs ->
            prefs[Keys.APPEND_MODE] = enabled
        }
    }

    suspend fun updateAutoSpeakTranscribed(enabled: Boolean) {
        context.voicePadDataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEAK_TRANSCRIBED] = enabled
        }
    }

    suspend fun updateContinuousMode(enabled: Boolean) {
        context.voicePadDataStore.edit { prefs ->
            prefs[Keys.CONTINUOUS_MODE] = enabled
        }
    }
}
