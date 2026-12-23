package com.aftabkhan.akcompanion.core.ai

import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import java.util.Locale

sealed interface ParsedCommand {
    data class Torch(val enabled: Boolean) : ParsedCommand
    data class Timer(val seconds: Int, val label: String) : ParsedCommand
    data class Alarm(val hour: Int, val minute: Int, val label: String = "RUAK Alarm") : ParsedCommand
    data class OpenApp(val appQuery: String) : ParsedCommand
    data class Call(val target: String) : ParsedCommand
    data class AddTask(val text: String) : ParsedCommand
    data class AddMemory(val content: String) : ParsedCommand
    data class Search(val query: String) : ParsedCommand
    data class WhatsApp(val recipient: String, val message: String) : ParsedCommand
    data class Sms(val recipient: String, val message: String) : ParsedCommand
    data class SetVolume(val levelPercent: Int? = null, val direction: String = "", val stream: String = "MEDIA") : ParsedCommand
    data class OpenSetting(val target: String) : ParsedCommand
    data object Telemetry : ParsedCommand
    data object LockScreen : ParsedCommand
    data class SwitchTheme(val theme: EnvironmentTheme) : ParsedCommand
}

object CommandParser {

    private val WAKE_PREFIX = Regex("^(?:oye|hey|sun|arre|hello|hi)?\\s*(?:ruak|ak)[,:.!?\\s]+", RegexOption.IGNORE_CASE)

    fun stripWakePrefix(rawText: String): String =
        rawText.trim().replace(WAKE_PREFIX, "").trim()

    fun parse(rawText: String): ParsedCommand? {
        val text = stripWakePrefix(rawText)
        if (text.isBlank()) return null
        val low = text.lowercase(Locale.ROOT)

        if (Regex("(lock screen|screen lock|lock phone|phone lock|screen band kar)").containsMatchIn(low)) {
            return ParsedCommand.LockScreen
        }

        if (Regex("(flashlight|torch|batti|light)").containsMatchIn(low)) {
            if (Regex("(on|chalu|jala|start|khol)").containsMatchIn(low)) return ParsedCommand.Torch(true)
            if (Regex("(off|band|bujha|stop)").containsMatchIn(low)) return ParsedCommand.Torch(false)
        }

        // Volume fast-path
        if (Regex("(volume|awaaz|sound)").containsMatchIn(low)) {
            val stream = if (low.contains("ring")) "RING" else "MEDIA"
            Regex("(\\d{1,3})\\s*%?").find(low)?.let { m ->
                val pct = m.groupValues[1].toIntOrNull()?.coerceIn(0, 100)
                if (pct != null && !low.contains("alarm")) {
                    return ParsedCommand.SetVolume(levelPercent = pct, stream = stream)
                }
            }
            if (Regex("(mute|silent|zero|band|chup)").containsMatchIn(low)) return ParsedCommand.SetVolume(direction = "MUTE", stream = stream)
            if (Regex("(full|max|100)").containsMatchIn(low)) return ParsedCommand.SetVolume(direction = "MAX", stream = stream)
            if (Regex("(up|badha|tez|zyada|increase|high)").containsMatchIn(low)) return ParsedCommand.SetVolume(direction = "UP", stream = stream)
            if (Regex("(down|kam|dheere|low|decrease)").containsMatchIn(low)) return ParsedCommand.SetVolume(direction = "DOWN", stream = stream)
        }

        // Timer fast-path (supports both "timer 10 min" and "10 minute ka timer laga")
        Regex("(?:timer|countdown|focus)\\s*(?:lagao|laga|set|start|for|do)?\\s*(\\d+)\\s*(min|minute|minutes|sec|second|seconds|m|s)?")
            .find(low)?.let { m ->
                val value = m.groupValues[1].toIntOrNull() ?: return@let
                val unit = m.groupValues[2].ifBlank { "min" }
                val seconds = if (unit.startsWith("s")) value else value * 60
                return ParsedCommand.Timer(seconds, "$value ${if (unit.startsWith("s")) "sec" else "min"}")
            }
        Regex("(\\d+)\\s*(min|minute|minutes|sec|second|seconds)\\s*(?:ka|ki)?\\s*(?:timer|countdown|focus)")
            .find(low)?.let { m ->
                val value = m.groupValues[1].toIntOrNull() ?: return@let
                val unit = m.groupValues[2]
                val seconds = if (unit.startsWith("s")) value else value * 60
                return ParsedCommand.Timer(seconds, "$value ${if (unit.startsWith("s")) "sec" else "min"}")
            }

        Regex("alarm.*?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(low)?.let { m ->
            var hour = m.groupValues[1].toIntOrNull() ?: return@let
            val minute = m.groupValues[2].toIntOrNull() ?: 0
            val mer = m.groupValues[3]
            if (mer == "pm" && hour in 1..11) hour += 12
            if (mer == "am" && hour == 12) hour = 0
            if (hour in 0..23 && minute in 0..59) return ParsedCommand.Alarm(hour, minute)
        }

        // Explicit WhatsApp / SMS syntax
        Regex("^(?:whatsapp|wa)\\s+([^:]+):\\s*(.+)$", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            return ParsedCommand.WhatsApp(m.groupValues[1].trim(), m.groupValues[2].trim())
        }
        Regex("^(?:sms|message)\\s+([^:]+):\\s*(.+)$", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            return ParsedCommand.Sms(m.groupValues[1].trim(), m.groupValues[2].trim())
        }

        // Settings panel shortcut
        if (Regex("(wifi|wi-fi|bluetooth|display|battery|sound)\\s*(settings|setting|panel|kholo|open)").containsMatchIn(low)) {
            val target = when {
                low.contains("wifi") || low.contains("wi-fi") -> "WIFI"
                low.contains("bluetooth") -> "BLUETOOTH"
                low.contains("display") -> "DISPLAY"
                low.contains("sound") -> "SOUND"
                low.contains("battery") -> "BATTERY"
                else -> "SETTINGS"
            }
            return ParsedCommand.OpenSetting(target)
        }

        // App launch (supports "open whatsapp" and "whatsapp kholo/chala")
        Regex("(?:open|kholo|khol|launch|chala|start)\\s+([a-z0-9 ]{2,24})").find(low)?.let { m ->
            val target = m.groupValues[1].trim().replace(Regex("\\s*(app|kar|de|do)$"), "").trim()
            if (target.isNotEmpty() && !target.contains("setting")) return ParsedCommand.OpenApp(target)
        }
        Regex("^([a-z0-9]{2,18})\\s+(?:kholo|khol de|open kar|chala de)$").find(low)?.let { m ->
            return ParsedCommand.OpenApp(m.groupValues[1].trim())
        }

        Regex("(?:call|dial|phone lagao|call kar)\\s+([a-z0-9+\\s-]{2,24})").find(low)?.let { m ->
            return ParsedCommand.Call(m.groupValues[1].trim())
        }

        Regex("^(?:note|task|remind|likh lo|add note|add task)[:\\s-]+(.+)", RegexOption.IGNORE_CASE)
            .find(text)?.let { m ->
                return ParsedCommand.AddTask(m.groupValues[1].trim())
            }

        Regex("^(?:remember|yaad rakh|yaad rakhna|save memory)[:\\s-]+(.+)", RegexOption.IGNORE_CASE)
            .find(text)?.let { m ->
                return ParsedCommand.AddMemory(m.groupValues[1].trim())
            }

        Regex("^(?:search|google|dhundo)\\s+(.+)", RegexOption.IGNORE_CASE)
            .find(text)?.let { m ->
                return ParsedCommand.Search(m.groupValues[1].trim())
            }

        if (Regex("(battery|status|telemetry|charge kitna)").containsMatchIn(low)) {
            return ParsedCommand.Telemetry
        }

        if (Regex("(cipher|cipher grid|hologram)\\s*(mode|theme)?$").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.CIPHER_GRID)
        }
        if (Regex("(chrono|chrono obsidian|obsidian)\\s*(mode|theme)?$").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.CHRONO_OBSIDIAN)
        }
        if (Regex("(event horizon|horizon)\\s*(mode|theme)?$").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.EVENT_HORIZON)
        }
        if (Regex("(solar bronze|bronze)\\s*(mode|theme)?$").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.SOLAR_BRONZE)
        }
        if (Regex("(crimson stealth|crimson)\\s*(mode|theme)?$").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.CRIMSON_STEALTH)
        }
        if (Regex("(twilight slate|twilight)\\s*(mode|theme)?$").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.TWILIGHT_SLATE)
        }
        if (Regex("(titanium mist|titanium)\\s*(mode|theme)?$").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.TITANIUM_MIST)
        }
        if (Regex("(void cyan|cyan)\\s*(mode|theme)?$").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.VOID_CYAN)
        }

        return null
    }
}
