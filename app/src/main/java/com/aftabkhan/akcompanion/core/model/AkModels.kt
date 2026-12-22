package com.aftabkhan.akcompanion.core.model

enum class AkScreen(val label: String) {
    BOOT("Boot"),
    HUD("HUD"),
    STUDIO("Studio"),
    COMMAND("Tasks"),
    VAULT("Vault"),
    DOSSIER("Dossier")
}

enum class CompanionMode(val label: String, val greeting: String) {
    YAAR("Yaar", "Bol. Kya scene hai aaj?"),
    SUKOON("Sukoon", "Shanti se baith. Bolna hai to bol, warna silent reh."),
    NIGHT_OWL("Night Owl", "Raat gehri hai. Dimag mein jo chal raha hai, seedha rakh."),
    COMMAND("Command", "Execution channel active. Task batao.")
}

enum class AvatarType(val displayName: String, val tag: String) {
    BAT_MECH_CORE("BAT Mech Core", "DEFAULT"),
    HOLOGRAM_ENTITY("Hologram Entity", "SCI-FI"),
    SENTIENT_ORB("Sentient Orb", "OPTIC"),
    HOLOGRAPHIC_PRISM("Holographic Prism", "CRYSTAL"),
    STEALTH_POD("Stealth Pod", "RECON"),
    QUANTUM_SINGULARITY("Quantum Singularity", "VOID"),
    CHRONOS_HELIX("Chronos Helix", "GYRO")
}

enum class EnvironmentTheme(val displayName: String, val desc: String, val bgStyle: BgStyle) {
    DARK_HOLLYWOOD("Dark Hollywood", "Obsidian mist, moonlight rays, bronze rim", BgStyle.HOLLYWOOD),
    MATRIX_HOLOGRAM("Matrix Hologram", "Encrypted streams, 3D holo floor, scanlines", BgStyle.MATRIX),
    OBSIDIAN_GOLD("Obsidian Gold", "Matte onyx & antique brass dust", BgStyle.MIST),
    CYBER_CYAN("Cyber Cyan", "Stealth navy & cold coordinate rays", BgStyle.RADAR),
    TWILIGHT_VIOLET("Twilight Violet", "Nocturnal plum haze & moonlight calm", BgStyle.MIST),
    CRIMSON_NOIR("Crimson Noir", "Dark slate & low ember flare", BgStyle.HOLLYWOOD),
    ASTRAL_STEEL("Astral Steel", "Brushed titanium & starlight sweep", BgStyle.STARFIELD),
    SOLAR_AMBER("Solar Amber", "Warm charcoal & calm amber glow", BgStyle.MIST)
}

enum class BgStyle {
    HOLLYWOOD,
    MATRIX,
    MIST,
    RADAR,
    STARFIELD
}

enum class VoiceState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    SUKOON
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
    val source: String = "",
    val timestamp: String
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val mediaVolumePercent: Int = 0
)

data class LaunchableApp(
    val label: String,
    val packageName: String
)
