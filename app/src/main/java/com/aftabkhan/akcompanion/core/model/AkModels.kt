package com.aftabkhan.akcompanion.core.model

enum class AkScreen(val label: String) {
    BOOT("Boot"),
    HOME("Home"),
    STUDIO("Studio"),
    TASKS("Tasks"),
    VAULT("Vault"),
    DOSSIER("Dossier")
}

enum class StudioTab(val label: String) {
    AVATARS("AVATARS"),
    THEMES("THEMES"),
    VOICE("VOICE")
}

enum class AkRoute(
    val label: String,
    val category: String,
    val bottomTab: AkScreen?
) {
    HOME_HUD("Home HUD", "COMPANION", AkScreen.HOME),
    MORPH_LAB("Morph Lab", "COMPANION", AkScreen.STUDIO),
    ENVIRONMENTS("Environments & Themes", "COMPANION", AkScreen.STUDIO),
    VOICE_LAB("Voice & Audio Lab", "COMPANION", AkScreen.STUDIO),

    TASK_TOOLS("Task Tools", "UTILITIES", AkScreen.TASKS),
    NOTES_CHECKLISTS("Notes & Checklists", "UTILITIES", AkScreen.TASKS),
    ROUTINES("Routines & Reminders", "UTILITIES", AkScreen.TASKS),

    MEMORY_VAULT("Memory Vault", "MEMORY & INTELLIGENCE", AkScreen.VAULT),
    CONVERSATION_HISTORY("Conversation History", "MEMORY & INTELLIGENCE", null),
    AI_ENGINE_SETUP("AI Engine & API Setup", "MEMORY & INTELLIGENCE", null),

    PERMISSIONS("Permissions & Device Access", "SYSTEM", null),
    BACKGROUND_OVERLAY("Background & Overlay", "SYSTEM", null),
    PREFERENCES("Preferences", "SYSTEM", null),
    DEVELOPER_DOSSIER("Developer Dossier", "SYSTEM", null)
}

enum class CompanionMode(val label: String, val ambientNote: String) {
    COMPANION("COMPANION", "Balanced"),
    CALM("CALM", "Quiet"),
    NIGHT("NIGHT", "Nocturnal"),
    COMMAND("COMMAND", "Direct")
}

enum class AvatarType(val displayName: String, val summary: String) {
    ASTROLABE(
        "Kinetic Astrolabe",
        "Counter-rotating titanium and tungsten-gold gyro rings around a breathing nucleus."
    ),
    FERROFLUID(
        "Obsidian Ferrofluid",
        "Liquid-metal magnetic sphere with organic ripples and molten-gold inner veins."
    ),
    EVENT_HORIZON(
        "Event Horizon",
        "Pitch-black gravitational singularity bending silver and deep indigo light arcs."
    ),
    AETHER_MONOLITH(
        "Aether Monolith",
        "Faceted smoked-obsidian crystal sculpture with subtle ice-silver optical caustics."
    ),
    STEALTH_CORE(
        "Stealth Core",
        "Forged-carbon aerodynamic artifact with brushed tungsten plates and amber optics."
    ),
    CIPHER_ENTITY(
        "Cipher Entity",
        "Volumetric holographic scan-planes, depth rings, and cold emerald-cyan telemetry."
    ),
    BAT(
        "Bat",
        "Razor-sharp matte-titanium winged mechanical entity with glowing optical accents."
    )
}

enum class EnvironmentTheme(
    val displayName: String,
    val desc: String,
    val bgStyle: BgStyle
) {
    CHRONO_OBSIDIAN(
        "Chrono Obsidian",
        "Crushed obsidian black with brushed tungsten gold and subtle overhead studio depth.",
        BgStyle.CHRONO
    ),
    CIPHER_GRID(
        "Cipher Grid",
        "Deep dark sci-fi perspective hologram floor with subtle cascading encrypted data traces and cold teal accents.",
        BgStyle.CIPHER
    ),
    EVENT_HORIZON(
        "Event Horizon",
        "Pure deep space void with cold silver-white light arcs and deep ultraviolet accents.",
        BgStyle.VOID
    ),
    SOLAR_BRONZE(
        "Solar Bronze",
        "Warm matte charcoal with weathered antique bronze highlights and ambient ember glow.",
        BgStyle.AMBIENT
    ),
    CRIMSON_STEALTH(
        "Crimson Stealth",
        "Forged carbon obsidian with sharp tactical crimson-amber highlights.",
        BgStyle.NOIR
    ),
    TWILIGHT_SLATE(
        "Twilight Slate",
        "Midnight indigo depth with soft muted violet ambient refraction.",
        BgStyle.AMBIENT
    ),
    TITANIUM_MIST(
        "Titanium Mist",
        "Brushed dark steel atmosphere with crisp platinum-silver edges.",
        BgStyle.SWEEP
    ),
    VOID_CYAN(
        "Void Cyan",
        "Pure pitch obsidian with electric ice-cyan and sapphire geometry.",
        BgStyle.VOID
    )
}

enum class BgStyle {
    CHRONO,
    VOID,
    NOIR,
    CIPHER,
    AMBIENT,
    SWEEP
}

enum class VoiceState(val displayLabel: String) {
    IDLE("STANDBY"),
    LISTENING("LISTENING"),
    THINKING("THINKING"),
    SPEAKING("SPEAKING"),
    CALM("STANDBY")
}

enum class RuakStatusBadge(val label: String) {
    KEY_REQUIRED("KEY REQUIRED"),
    STANDBY("STANDBY"),
    LISTENING("LISTENING"),
    THINKING("THINKING"),
    SPEAKING("SPEAKING")
}

enum class VoiceTone(val label: String, val pitchShift: Float) {
    GROUNDED("Grounded", 0f),
    CALM("Calm", -0.08f),
    SHARP("Sharp", 0.05f),
    WHISPER("Whisper", -0.14f)
}

enum class PauseSensitivity(val label: String, val silenceMs: Long) {
    FAST("Fast", 380L),
    BALANCED("Balanced", 700L),
    RELAXED("Relaxed", 1150L)
}

object MemoryCategories {
    val ALL = listOf(
        "Identity",
        "Preferences",
        "Projects",
        "Moments",
        "Notes"
    )

    fun normalize(raw: String): String = when (raw.trim()) {
        "Core Identity", "Identity" -> "Identity"
        "Routine & Preferences", "Preferences" -> "Preferences"
        "Active Projects", "Projects" -> "Projects"
        "Key Moments", "Moments" -> "Moments"
        else -> "Notes"
    }
}

enum class VoiceEngineMode(val label: String) {
    GEMINI_STUDIO("GEMINI STUDIO"),
    NATIVE_NEURAL("NATIVE NEURAL")
}

enum class GeminiStudioVoice(val voiceName: String, val roleLabel: String) {
    PUCK("Puck", "Natural Casual Male"),
    CHARON("Charon", "Deep Grounded Male"),
    FENRIR("Fenrir", "Bold Sharp Male"),
    AOEDE("Aoede", "Warm Natural Female"),
    KORE("Kore", "Calm Soft Female")
}

data class DeviceVoiceInfo(
    val id: String,
    val displayLabel: String,
    val localeTag: String,
    val isNetwork: Boolean,
    val quality: Int
)

data class VoiceConfig(
    val speed: Float = 0.98f,
    val pitch: Float = 1.00f,
    val tone: VoiceTone = VoiceTone.GROUNDED,
    val localeTag: String = "hi-IN",
    val pauseSensitivity: PauseSensitivity = PauseSensitivity.BALANCED,
    val engineMode: VoiceEngineMode = VoiceEngineMode.GEMINI_STUDIO,
    val studioVoice: GeminiStudioVoice = GeminiStudioVoice.PUCK,
    val preferredDeviceVoice: String = ""
)

enum class AiProviderType(val label: String) {
    GEMINI("Gemini Direct"),
    THIRD_PARTY("3rd-Party API")
}

enum class KeyHealthStatus(val label: String) {
    ACTIVE("Active"),
    STANDBY("Standby"),
    COOLDOWN("Cooldown 60s"),
    INVALID("Invalid")
}

data class GeminiKeyEntry(
    val id: String,
    val label: String,
    val maskedKey: String,
    val status: KeyHealthStatus = KeyHealthStatus.STANDBY,
    val cooldownUntilMs: Long = 0L
)

enum class ThirdPartyPreset(val displayName: String, val defaultBaseUrl: String) {
    GROQ("Groq", "https://api.groq.com/openai/v1"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1"),
    OPENAI("OpenAI", "https://api.openai.com/v1"),
    DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1"),
    CUSTOM("Custom URL", "")
}

data class ThirdPartyProfile(
    val id: String,
    val label: String,
    val preset: ThirdPartyPreset = ThirdPartyPreset.GROQ,
    val baseUrl: String = ThirdPartyPreset.GROQ.defaultBaseUrl,
    val model: String = "",
    val hasKey: Boolean = false,
    val maskedKey: String = ""
)

data class AiAction(
    val type: String = "NONE",
    val params: Map<String, String> = emptyMap()
)

data class StructuredAiReply(
    val reply: String,
    val speak: String,
    val action: AiAction = AiAction()
)

data class ActionFeedback(
    val badge: String,
    val detail: String
)

data class ChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val mode: CompanionMode,
    val timestamp: String
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val mediaVolumePercent: Int = 0,
    val ringVolumePercent: Int = 0,
    val isOnline: Boolean = true
)

data class LaunchableApp(
    val label: String,
    val packageName: String
)

data class ContactEntry(
    val name: String,
    val number: String
)
