package com.aftabkhan.akcompanion.core.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.core.model.VoiceConfig
import com.aftabkhan.akcompanion.core.model.VoiceTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.akDataStore by preferencesDataStore(name = "ak_preferences")

data class AkSettingsState(
    val theme: EnvironmentTheme = EnvironmentTheme.DARK_HOLLYWOOD,
    val avatar: AvatarType = AvatarType.BAT_MECH_CORE,
    val mode: CompanionMode = CompanionMode.YAAR,
    val bgIntensity: Float = 0.85f,
    val autoTalk: Boolean = false,
    val voiceConfig: VoiceConfig = VoiceConfig(),
    val geminiModel: String = "gemini-2.5-flash"
)

class AkPreferences(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val AVATAR = stringPreferencesKey("avatar")
        val MODE = stringPreferencesKey("mode")
        val BG_INTENSITY = floatPreferencesKey("bg_intensity")
        val AUTO_TALK = booleanPreferencesKey("auto_talk")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_TONE = stringPreferencesKey("voice_tone")
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
    }

    val settingsFlow: Flow<AkSettingsState> = context.akDataStore.data.map { p ->
        AkSettingsState(
            theme = p[Keys.THEME]?.let { runCatching { EnvironmentTheme.valueOf(it) }.getOrNull() }
                ?: EnvironmentTheme.DARK_HOLLYWOOD,
            avatar = p[Keys.AVATAR]?.let { runCatching { AvatarType.valueOf(it) }.getOrNull() }
                ?: AvatarType.BAT_MECH_CORE,
            mode = p[Keys.MODE]?.let { runCatching { CompanionMode.valueOf(it) }.getOrNull() }
                ?: CompanionMode.YAAR,
            bgIntensity = (p[Keys.BG_INTENSITY] ?: 0.85f).coerceIn(0f, 1f),
            autoTalk = p[Keys.AUTO_TALK] ?: false,
            voiceConfig = VoiceConfig(
                speed = (p[Keys.VOICE_SPEED] ?: 1.0f).coerceIn(0.7f, 1.5f),
                pitch = (p[Keys.VOICE_PITCH] ?: 0.96f).coerceIn(0.7f, 1.3f),
                tone = p[Keys.VOICE_TONE]?.let { runCatching { VoiceTone.valueOf(it) }.getOrNull() }
                    ?: VoiceTone.GROUNDED,
                localeTag = p[Keys.VOICE_LOCALE] ?: "en-IN"
            ),
            geminiModel = p[Keys.GEMINI_MODEL]?.ifBlank { "gemini-2.5-flash" } ?: "gemini-2.5-flash"
        )
    }

    suspend fun setTheme(theme: EnvironmentTheme) {
        context.akDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setAvatar(avatar: AvatarType) {
        context.akDataStore.edit { it[Keys.AVATAR] = avatar.name }
    }

    suspend fun setMode(mode: CompanionMode) {
        context.akDataStore.edit { it[Keys.MODE] = mode.name }
    }

    suspend fun setBgIntensity(intensity: Float) {
        context.akDataStore.edit { it[Keys.BG_INTENSITY] = intensity.coerceIn(0f, 1f) }
    }

    suspend fun setAutoTalk(enabled: Boolean) {
        context.akDataStore.edit { it[Keys.AUTO_TALK] = enabled }
    }

    suspend fun setVoiceConfig(config: VoiceConfig) {
        context.akDataStore.edit {
            it[Keys.VOICE_SPEED] = config.speed.coerceIn(0.7f, 1.5f)
            it[Keys.VOICE_PITCH] = config.pitch.coerceIn(0.7f, 1.3f)
            it[Keys.VOICE_TONE] = config.tone.name
            it[Keys.VOICE_LOCALE] = config.localeTag
        }
    }

    suspend fun setGeminiModel(model: String) {
        context.akDataStore.edit { it[Keys.GEMINI_MODEL] = model.trim().ifBlank { "gemini-2.5-flash" } }
    }
}
