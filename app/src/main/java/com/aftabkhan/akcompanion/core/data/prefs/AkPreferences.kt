package com.aftabkhan.akcompanion.core.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aftabkhan.akcompanion.core.model.AiProviderType
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.core.model.PauseSensitivity
import com.aftabkhan.akcompanion.core.model.ThirdPartyPreset
import com.aftabkhan.akcompanion.core.model.ThirdPartyProfile
import com.aftabkhan.akcompanion.core.model.VoiceConfig
import com.aftabkhan.akcompanion.core.model.VoiceTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.akDataStore by preferencesDataStore(name = "ak_preferences")

data class AkSettingsState(
    val theme: EnvironmentTheme = EnvironmentTheme.CHRONO_OBSIDIAN,
    val avatar: AvatarType = AvatarType.ASTROLABE,
    val mode: CompanionMode = CompanionMode.COMPANION,
    val bgIntensity: Float = 0.90f,
    val lowPowerMode: Boolean = false,
    val autoTalk: Boolean = false,
    val bgServiceEnabled: Boolean = false,
    val lockScreenMode: Boolean = false,
    val floatingOverlayEnabled: Boolean = false,
    val autoStartOnBoot: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val showLiveTranscript: Boolean = true,
    val hapticFeedback: Boolean = true,
    val biometricVaultLock: Boolean = false,
    val smartFallback429: Boolean = true,
    val voiceConfig: VoiceConfig = VoiceConfig(),
    val geminiModel: String = "gemini-2.5-flash",
    val activeAiProvider: AiProviderType = AiProviderType.GEMINI,
    val autoFallbackToThirdParty: Boolean = true,
    val cachedGeminiModels: List<String> = emptyList(),
    val thirdPartyProfiles: List<ThirdPartyProfile> = emptyList(),
    val activeThirdPartyProfileId: String = "",
    val cachedThirdPartyModels: List<String> = emptyList()
)

class AkPreferences(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val AVATAR = stringPreferencesKey("avatar")
        val MODE = stringPreferencesKey("mode")
        val BG_INTENSITY = floatPreferencesKey("bg_intensity")
        val LOW_POWER_MODE = booleanPreferencesKey("low_power_mode")
        val AUTO_TALK = booleanPreferencesKey("auto_talk")
        val BG_SERVICE = booleanPreferencesKey("bg_service_enabled")
        val LOCK_SCREEN_MODE = booleanPreferencesKey("lock_screen_mode")
        val FLOATING_OVERLAY = booleanPreferencesKey("floating_overlay_enabled")
        val AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")
        val KEEP_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val SHOW_TRANSCRIPT = booleanPreferencesKey("show_live_transcript")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_vault_lock")
        val SMART_FALLBACK_429 = booleanPreferencesKey("smart_fallback_429")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_TONE = stringPreferencesKey("voice_tone")
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val PAUSE_SENSITIVITY = stringPreferencesKey("pause_sensitivity")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val ACTIVE_AI_PROVIDER = stringPreferencesKey("active_ai_provider")
        val AUTO_FALLBACK_TP = booleanPreferencesKey("auto_fallback_to_third_party")
        val CACHED_GEMINI_MODELS = stringPreferencesKey("cached_gemini_models_json")
        val TP_PROFILES = stringPreferencesKey("third_party_profiles_json")
        val ACTIVE_TP_ID = stringPreferencesKey("active_third_party_profile_id")
        val CACHED_TP_MODELS = stringPreferencesKey("cached_third_party_models_json")
    }

    val settingsFlow: Flow<AkSettingsState> = context.akDataStore.data.map { p ->
        val profiles = decodeProfiles(p[Keys.TP_PROFILES])
        val activeTpId = p[Keys.ACTIVE_TP_ID].orEmpty().ifBlank { profiles.firstOrNull()?.id.orEmpty() }
        AkSettingsState(
            theme = mapTheme(p[Keys.THEME]),
            avatar = mapAvatar(p[Keys.AVATAR]),
            mode = mapMode(p[Keys.MODE]),
            bgIntensity = (p[Keys.BG_INTENSITY] ?: 0.90f).coerceIn(0f, 1f),
            lowPowerMode = p[Keys.LOW_POWER_MODE] ?: false,
            autoTalk = p[Keys.AUTO_TALK] ?: false,
            bgServiceEnabled = p[Keys.BG_SERVICE] ?: false,
            lockScreenMode = p[Keys.LOCK_SCREEN_MODE] ?: false,
            floatingOverlayEnabled = p[Keys.FLOATING_OVERLAY] ?: false,
            autoStartOnBoot = p[Keys.AUTO_START_BOOT] ?: false,
            keepScreenAwake = p[Keys.KEEP_AWAKE] ?: false,
            showLiveTranscript = p[Keys.SHOW_TRANSCRIPT] ?: true,
            hapticFeedback = p[Keys.HAPTIC_FEEDBACK] ?: true,
            biometricVaultLock = p[Keys.BIOMETRIC_LOCK] ?: false,
            smartFallback429 = p[Keys.SMART_FALLBACK_429] ?: true,
            voiceConfig = VoiceConfig(
                speed = (p[Keys.VOICE_SPEED] ?: 1.0f).coerceIn(0.75f, 1.50f),
                pitch = (p[Keys.VOICE_PITCH] ?: 0.96f).coerceIn(0.75f, 1.35f),
                tone = p[Keys.VOICE_TONE]?.let { runCatching { VoiceTone.valueOf(it) }.getOrNull() }
                    ?: VoiceTone.GROUNDED,
                localeTag = p[Keys.VOICE_LOCALE] ?: "hi-IN",
                pauseSensitivity = p[Keys.PAUSE_SENSITIVITY]?.let {
                    runCatching { PauseSensitivity.valueOf(it) }.getOrNull()
                } ?: PauseSensitivity.BALANCED
            ),
            geminiModel = normalizeModelId(p[Keys.GEMINI_MODEL]),
            activeAiProvider = p[Keys.ACTIVE_AI_PROVIDER]?.let {
                runCatching { AiProviderType.valueOf(it) }.getOrNull()
            } ?: AiProviderType.GEMINI,
            autoFallbackToThirdParty = p[Keys.AUTO_FALLBACK_TP] ?: true,
            cachedGeminiModels = decodeStringList(p[Keys.CACHED_GEMINI_MODELS]),
            thirdPartyProfiles = profiles,
            activeThirdPartyProfileId = activeTpId,
            cachedThirdPartyModels = decodeStringList(p[Keys.CACHED_TP_MODELS])
        )
    }

    private fun mapTheme(raw: String?): EnvironmentTheme = when (raw) {
        "CHRONO_GOLD", "OBSIDIAN_NOIR", "DARK_HOLLYWOOD" -> EnvironmentTheme.CHRONO_OBSIDIAN
        "MATRIX_HOLOGRAM" -> EnvironmentTheme.CIPHER_GRID
        "ECLIPSE_GOLD", "OBSIDIAN_GOLD", "AMBER_DUSK" -> EnvironmentTheme.SOLAR_BRONZE
        "TITANIUM", "ASTRAL_STEEL" -> EnvironmentTheme.TITANIUM_MIST
        "CYBER_CYAN" -> EnvironmentTheme.VOID_CYAN
        "TWILIGHT_VIOLET" -> EnvironmentTheme.TWILIGHT_SLATE
        "CRIMSON_NOIR" -> EnvironmentTheme.CRIMSON_STEALTH
        null -> EnvironmentTheme.CHRONO_OBSIDIAN
        else -> runCatching { EnvironmentTheme.valueOf(raw) }.getOrDefault(EnvironmentTheme.CHRONO_OBSIDIAN)
    }

    private fun mapAvatar(raw: String?): AvatarType = when (raw) {
        "RESONATOR", "ORB", "SENTIENT_ORB" -> AvatarType.FERROFLUID
        "SINGULARITY", "QUANTUM_SINGULARITY" -> AvatarType.EVENT_HORIZON
        "PRISM", "HOLOGRAPHIC_PRISM", "HELIX", "CHRONOS_HELIX" -> AvatarType.AETHER_MONOLITH
        "POD", "STEALTH_POD" -> AvatarType.STEALTH_CORE
        "HOLOGRAM", "HOLOGRAM_ENTITY" -> AvatarType.CIPHER_ENTITY
        "BAT_MECH_CORE" -> AvatarType.BAT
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

    private fun normalizeModelId(raw: String?): String =
        raw.orEmpty()
            .trim()
            .replace(Regex("^(publishers/google/models/)+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^(models/)+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^(publishers/google/models/)+", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "gemini-2.5-flash" }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(list: List<String>): String = JSONArray().apply {
        list.distinct().forEach { put(it) }
    }.toString()

    private fun decodeProfiles(raw: String?): List<ThirdPartyProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    val baseUrl = o.optString("baseUrl").trim()
                    if (id.isEmpty()) continue
                    val preset = runCatching {
                        ThirdPartyPreset.valueOf(o.optString("preset", ThirdPartyPreset.CUSTOM.name))
                    }.getOrDefault(ThirdPartyPreset.CUSTOM)
                    add(
                        ThirdPartyProfile(
                            id = id,
                            label = o.optString("label").ifBlank { preset.displayName },
                            preset = preset,
                            baseUrl = baseUrl.ifBlank { preset.defaultBaseUrl },
                            model = o.optString("model").trim()
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeProfiles(list: List<ThirdPartyProfile>): String = JSONArray().apply {
        list.forEach { p ->
            put(
                JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("preset", p.preset.name)
                    put("baseUrl", p.baseUrl)
                    put("model", p.model)
                }
            )
        }
    }.toString()

    suspend fun setTheme(theme: EnvironmentTheme) { context.akDataStore.edit { it[Keys.THEME] = theme.name } }
    suspend fun setAvatar(avatar: AvatarType) { context.akDataStore.edit { it[Keys.AVATAR] = avatar.name } }
    suspend fun setMode(mode: CompanionMode) { context.akDataStore.edit { it[Keys.MODE] = mode.name } }
    suspend fun setBgIntensity(intensity: Float) { context.akDataStore.edit { it[Keys.BG_INTENSITY] = intensity.coerceIn(0f, 1f) } }
    suspend fun setLowPowerMode(enabled: Boolean) { context.akDataStore.edit { it[Keys.LOW_POWER_MODE] = enabled } }
    suspend fun setAutoTalk(enabled: Boolean) { context.akDataStore.edit { it[Keys.AUTO_TALK] = enabled } }
    suspend fun setBgServiceEnabled(enabled: Boolean) { context.akDataStore.edit { it[Keys.BG_SERVICE] = enabled } }
    suspend fun setLockScreenMode(enabled: Boolean) { context.akDataStore.edit { it[Keys.LOCK_SCREEN_MODE] = enabled } }
    suspend fun setFloatingOverlayEnabled(enabled: Boolean) { context.akDataStore.edit { it[Keys.FLOATING_OVERLAY] = enabled } }
    suspend fun setAutoStartOnBoot(enabled: Boolean) { context.akDataStore.edit { it[Keys.AUTO_START_BOOT] = enabled } }
    suspend fun setKeepScreenAwake(enabled: Boolean) { context.akDataStore.edit { it[Keys.KEEP_AWAKE] = enabled } }
    suspend fun setShowLiveTranscript(enabled: Boolean) { context.akDataStore.edit { it[Keys.SHOW_TRANSCRIPT] = enabled } }
    suspend fun setHapticFeedback(enabled: Boolean) { context.akDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled } }
    suspend fun setBiometricVaultLock(enabled: Boolean) { context.akDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled } }
    suspend fun setSmartFallback429(enabled: Boolean) { context.akDataStore.edit { it[Keys.SMART_FALLBACK_429] = enabled } }
    suspend fun setGeminiModel(model: String) { context.akDataStore.edit { it[Keys.GEMINI_MODEL] = normalizeModelId(model) } }
    suspend fun setActiveAiProvider(provider: AiProviderType) { context.akDataStore.edit { it[Keys.ACTIVE_AI_PROVIDER] = provider.name } }
    suspend fun setAutoFallbackToThirdParty(enabled: Boolean) { context.akDataStore.edit { it[Keys.AUTO_FALLBACK_TP] = enabled } }
    suspend fun setCachedGeminiModels(models: List<String>) { context.akDataStore.edit { it[Keys.CACHED_GEMINI_MODELS] = encodeStringList(models) } }
    suspend fun setThirdPartyProfiles(profiles: List<ThirdPartyProfile>) { context.akDataStore.edit { it[Keys.TP_PROFILES] = encodeProfiles(profiles) } }
    suspend fun setActiveThirdPartyProfileId(id: String) { context.akDataStore.edit { it[Keys.ACTIVE_TP_ID] = id } }
    suspend fun setCachedThirdPartyModels(models: List<String>) { context.akDataStore.edit { it[Keys.CACHED_TP_MODELS] = encodeStringList(models) } }

    suspend fun setVoiceConfig(config: VoiceConfig) {
        context.akDataStore.edit {
            it[Keys.VOICE_SPEED] = config.speed.coerceIn(0.75f, 1.50f)
            it[Keys.VOICE_PITCH] = config.pitch.coerceIn(0.75f, 1.35f)
            it[Keys.VOICE_TONE] = config.tone.name
            it[Keys.VOICE_LOCALE] = config.localeTag
            it[Keys.PAUSE_SENSITIVITY] = config.pauseSensitivity.name
        }
    }
}
