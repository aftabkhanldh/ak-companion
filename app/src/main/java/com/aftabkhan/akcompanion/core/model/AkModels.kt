package com.aftabkhan.akcompanion.core.model

enum class AkScreen(val label: String) {
    BOOT("Boot"),
    HOME("Home"),
    STUDIO("Studio"),
    TASKS("Tasks"),
    VAULT("Vault"),
    DOSSIER("Dossier")
}

enum class CompanionMode(val label: String, val greeting: String) {
    COMPANION("Companion", "Bol. Kya scene hai aaj?"),
    CALM("Calm", "Shanti se baith. Bolna hai to bol, warna silent reh."),
    NIGHT("Night", "Raat gehri hai. Dimag mein jo chal raha hai, seedha rakh."),
    COMMAND("Command", "Ready. Seedha kaam bata.")
}

enum class AvatarType(val displayName: String) {
    RESONATOR("Resonator"),
    BAT("Bat"),
    HOLOGRAM("Hologram"),
    ORB("Orb"),
    PRISM("Prism"),
    POD("Pod"),
    SINGULARITY("Singularity"),
    HELIX("Helix")
}

enum class EnvironmentTheme(
    val displayName: String,
    val desc: String,
    val bgStyle: BgStyle
) {
    OBSIDIAN_NOIR(
        "Obsidian Noir",
        "Matte obsidian depth with silver-bronze light",
        BgStyle.NOIR
    ),
    CIPHER_GRID(
        "Cipher Grid",
        "Holographic horizon grid and depth streams",
        BgStyle.CIPHER
    ),
    VOID_CYAN(
        "Void Cyan",
        "Pure OLED black, ice cyan and deep violet",
        BgStyle.VOID
    ),
    ECLIPSE_GOLD(
        "Eclipse Gold",
        "Deep charcoal with antique gold rim light",
        BgStyle.AMBIENT
    ),
    TWILIGHT_SLATE(
        "Twilight Slate",
        "Midnight indigo haze and muted violet",
        BgStyle.AMBIENT
    ),
    CRIMSON_STEALTH(
        "Crimson Stealth",
        "Obsidian slate with muted crimson horizon",
        BgStyle.NOIR
    ),
    TITANIUM(
        "Titanium",
        "Dark graphite sweep and cold silver light",
        BgStyle.SWEEP
    ),
    AMBER_DUSK(
        "Amber Dusk",
        "Deep charcoal glow with calm warm amber",
        BgStyle.AMBIENT
    )
}

enum class BgStyle {
    VOID,
    NOIR,
    CIPHER,
    AMBIENT,
    SWEEP
}

enum class VoiceState(val displayLabel: String) {
    IDLE("Ready"),
    LISTENING("Listening"),
    THINKING("Thinking"),
    SPEAKING("Speaking"),
    CALM("Calm")
}

enum class VoiceTone(val label: String, val pitchShift: Float) {
    GROUNDED("Grounded", 0f),
    CALM("Calm", -0.08f),
    SHARP("Sharp", 0.05f),
    WHISPER("Whisper", -0.14f)
}

object MemoryCategories {
    val ALL = listOf(
        "Core Identity",
        "Routine & Preferences",
        "Active Projects",
        "Key Moments",
        "Custom Notes"
    )
}

data class VoiceConfig(
    val speed: Float = 1.0f,
    val pitch: Float = 0.96f,
    val tone: VoiceTone = VoiceTone.GROUNDED,
    val localeTag: String = "en-IN"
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
    val isOnline: Boolean = true
)

data class LaunchableApp(
    val label: String,
    val packageName: String
)
