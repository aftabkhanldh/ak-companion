package com.aftabkhan.akcompanion.core.ai

import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import java.util.Locale

sealed interface ParsedCommand {
    data class Torch(val enabled: Boolean) : ParsedCommand
    data class Timer(val seconds: Int, val label: String) : ParsedCommand
    data class Alarm(val hour: Int, val minute: Int) : ParsedCommand
    data class OpenApp(val appQuery: String) : ParsedCommand
    data class Call(val target: String) : ParsedCommand
    data class AddTask(val text: String) : ParsedCommand
    data class AddMemory(val content: String) : ParsedCommand
    data class Search(val query: String) : ParsedCommand
    data object Telemetry : ParsedCommand
    data object LockScreen : ParsedCommand
    data class SwitchTheme(val theme: EnvironmentTheme) : ParsedCommand
}

object CommandParser {

    fun parse(rawText: String): ParsedCommand? {
        val text = rawText.trim()
        val low = text.lowercase(Locale.ROOT)

        if (Regex("(lock screen|screen lock|lock phone|phone lock)").containsMatchIn(low)) {
            return ParsedCommand.LockScreen
        }

        if (Regex("(flashlight|torch|light)").containsMatchIn(low)) {
            if (Regex("(on|chalu|jala|start)").containsMatchIn(low)) return ParsedCommand.Torch(true)
            if (Regex("(off|band|bujha|stop)").containsMatchIn(low)) return ParsedCommand.Torch(false)
        }

        Regex("(?:timer|countdown|focus)\\s*(?:lagao|set|start|for)?\\s*(\\d+)\\s*(min|minute|minutes|sec|second|seconds|m|s)?")
            .find(low)?.let { m ->
                val value = m.groupValues[1].toIntOrNull() ?: return@let
                val unit = m.groupValues[2].ifBlank { "min" }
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

        Regex("(?:open|kholo|launch|chala)\\s+([a-z0-9 ]{2,24})").find(low)?.let { m ->
            return ParsedCommand.OpenApp(m.groupValues[1].trim())
        }

        Regex("(?:call|dial|phone lagao)\\s+([a-z0-9+\\s-]{2,20})").find(low)?.let { m ->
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

        if (Regex("(battery|status|telemetry|charge)").containsMatchIn(low)) {
            return ParsedCommand.Telemetry
        }

        if (Regex("(cipher|cipher grid|grid|hologram)\\s*(mode|theme)?").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.CIPHER_GRID)
        }
        if (Regex("(chrono|chrono obsidian|obsidian)\\s*(mode|theme)?").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.CHRONO_OBSIDIAN)
        }
        if (Regex("(event horizon|horizon)\\s*(mode|theme)?").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.EVENT_HORIZON)
        }
        if (Regex("(solar bronze|bronze)\\s*(mode|theme)?").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.SOLAR_BRONZE)
        }
        if (Regex("(crimson stealth|crimson)\\s*(mode|theme)?").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.CRIMSON_STEALTH)
        }
        if (Regex("(twilight slate|twilight)\\s*(mode|theme)?").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.TWILIGHT_SLATE)
        }
        if (Regex("(titanium mist|titanium)\\s*(mode|theme)?").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.TITANIUM_MIST)
        }
        if (Regex("(void cyan|cyan)\\s*(mode|theme)?").containsMatchIn(low)) {
            return ParsedCommand.SwitchTheme(EnvironmentTheme.VOID_CYAN)
        }

        return null
    }
}
