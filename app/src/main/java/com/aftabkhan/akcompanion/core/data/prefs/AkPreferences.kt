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
    val theme: EnvironmentTheme = EnvironmentTheme.CHRONO_GOLD,
    val avatar: AvatarType = AvatarType.ASTROLABE,
    val mode: CompanionMode = CompanionMode.COMPANION,
    val bgIntensity: Float = 0.90f,
    val lowPowerMode: Boolean = false,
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
        val LOW_POWER_MODE = booleanPreferencesKey("low_power_mode")
        val AUTO_TALK = booleanPreferencesKey("auto_talk")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_TONE = stringPreferencesKey("voice_tone")
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
    }

    val settingsFlow: Flow<AkSettingsState> = context.akDataStore.data.map { p ->
        AkSettingsState(
            theme = mapTheme(p[Keys.THEME]),
            avatar = mapAvatar(p[Keys.AVATAR]),
            mode = mapMode(p[Keys.MODE]),
            bgIntensity = (p[Keys.BG_INTENSITY] ?: 0.90f).coerceIn(0f, 1f),
            lowPowerMode = p[Keys.LOW_POWER_MODE] ?: false,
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

    private fun mapTheme(raw: String?): EnvironmentTheme = when (raw) {
        "ECLIPSE_GOLD", "OBSIDIAN_GOLD" -> EnvironmentTheme.CHRONO_GOLD
        "DARK_HOLLYWOOD" -> EnvironmentTheme.OBSIDIAN_NOIR
        "MATRIX_HOLOGRAM" -> EnvironmentTheme.CIPHER_GRID
        "CYBER_CYAN" -> EnvironmentTheme.VOID_CYAN
        "TWILIGHT_VIOLET" -> EnvironmentTheme.TWILIGHT_SLATE
        "CRIMSON_NOIR" -> EnvironmentTheme.CRIMSON_STEALTH
        "ASTRAL_STEEL" -> EnvironmentTheme.TITANIUM
        "SOLAR_AMBER" -> EnvironmentTheme.AMBER_DUSK
        null -> EnvironmentTheme.CHRONO_GOLD
        else -> runCatching { EnvironmentTheme.valueOf(raw) }.getOrDefault(EnvironmentTheme.CHRONO_GOLD)
    }

    private fun mapAvatar(raw: String?): AvatarType = when (raw) {
        "BAT_MECH_CORE" -> AvatarType.BAT
        "HOLOGRAM_ENTITY" -> AvatarType.HOLOGRAM
        "SENTIENT_ORB" -> AvatarType.ORB
        "HOLOGRAPHIC_PRISM" -> AvatarType.PRISM
        "STEALTH_POD" -> AvatarType.POD
        "QUANTUM_SINGULARITY" -> AvatarType.SINGULARITY
        "CHRONOS_HELIX" -> AvatarType.HELIX
        null -> AvatarType.ASTROLABE
        else -> runCatching { AvatarType.valueOf(raw) }.getOrDefault(AvatarType.ASTROLABE)
    }

    private fun mapMode(raw: String?): CompanionMode = when (raw) {
        "YAAR" -> CompanionMode.COMPANION
        "SUKOON" -> CompanionMode.CALM
        "NIGHT_OWL" -> CompanionMode.NIGHT
        null -> CompanionMode.COMPANION
        else -> runCatching { CompanionMode.valueOf(raw) }.getOrDefault(CompanionMode.COMPANION)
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

    suspend fun setLowPowerMode(enabled: Boolean) {
        context.akDataStore.edit { it[Keys.LOW_POWER_MODE] = enabled }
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
