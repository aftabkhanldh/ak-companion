package com.aftabkhan.akcompanion.core.model

enum class AkScreen(val label: String) {
    BOOT("Boot"),
    HOME("Home"),
    STUDIO("Studio"),
    TASKS("Tasks"),
    VAULT("Vault"),
    DOSSIER("Dossier")
}

/**
 * Full categorized navigation routes across Companion, Utilities, Memory & Intelligence, and System.
 */
enum class AkRoute(
    val label: String,
    val category: String,
    val bottomTab: AkScreen?
) {
    // Companion
    HOME_HUD("Home HUD", "COMPANION", AkScreen.HOME),
    MORPH_LAB("Morph Lab", "COMPANION", AkScreen.STUDIO),
    ENVIRONMENTS("Environments & Themes", "COMPANION", AkScreen.STUDIO),
    VOICE_LAB("Voice & Audio Lab", "COMPANION", AkScreen.STUDIO),

    // Utilities
    TASK_TOOLS("Task Tools", "UTILITIES", AkScreen.TASKS),
    NOTES_CHECKLISTS("Notes & Checklists", "UTILITIES", AkScreen.TASKS),
    ROUTINES("Routines & Reminders", "UTILITIES", AkScreen.TASKS),

    // Memory & Intelligence
    MEMORY_VAULT("Memory Vault", "MEMORY & INTELLIGENCE", AkScreen.VAULT),
    CONVERSATION_HISTORY("Conversation History", "MEMORY & INTELLIGENCE", null),
    AI_ENGINE_SETUP("AI Engine & API Setup", "MEMORY & INTELLIGENCE", null),

    // System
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

enum class AvatarType(val displayName: String) {
    ASTROLABE("Kinetic Astrolabe"),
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
    CHRONO_GOLD(
        "Chrono Gold",
        "Obsidian canvas, tungsten gold and titanium",
        BgStyle.CHRONO
    ),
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
