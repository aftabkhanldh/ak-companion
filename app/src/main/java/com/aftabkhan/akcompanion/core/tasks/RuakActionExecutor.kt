package com.aftabkhan.akcompanion.core.tasks

import com.aftabkhan.akcompanion.AkApplication
import com.aftabkhan.akcompanion.core.model.ActionFeedback
import com.aftabkhan.akcompanion.core.model.AiAction
import com.aftabkhan.akcompanion.core.model.MemoryCategories
import com.aftabkhan.akcompanion.core.system.SystemAccessHelper
import java.util.Locale

data class ActionExecutionOutcome(
    val feedback: ActionFeedback? = null,
    val torchState: Boolean? = null,
    val startTimerSeconds: Int? = null,
    val timerLabel: String = "RUAK Timer",
    val telemetryUpdated: Boolean = false
)

/**
 * Single unified executor for all 14 structured AI action types + offline fast-path tasks.
 * Never throws; always returns a clean user-facing ActionFeedback badge.
 */
object RuakActionExecutor {

    suspend fun execute(app: AkApplication, action: AiAction): ActionExecutionOutcome {
        val type = action.type.trim().uppercase(Locale.ROOT)
        val p = action.params
        if (type.isBlank() || type == "NONE") return ActionExecutionOutcome()

        return runCatching {
            when (type) {
                "TORCH_ON" -> {
                    val (enabled, msg) = app.taskExecutor.setTorch(true)
                    ActionExecutionOutcome(
                        feedback = ActionFeedback("EXECUTED", msg),
                        torchState = enabled
                    )
                }
                "TORCH_OFF" -> {
                    val (enabled, msg) = app.taskExecutor.setTorch(false)
                    ActionExecutionOutcome(
                        feedback = ActionFeedback("EXECUTED", msg),
                        torchState = enabled
                    )
                }
                "SET_TIMER" -> {
                    val sec = p["seconds"]?.toIntOrNull()?.coerceAtLeast(1) ?: 300
                    val label = p["label"]?.ifBlank { "RUAK Timer" } ?: "RUAK Timer"
                    app.taskExecutor.setSystemTimer(sec, label)
                    val display = if (sec >= 60 && sec % 60 == 0) "${sec / 60} min" else "${sec}s"
                    ActionExecutionOutcome(
                        feedback = ActionFeedback("EXECUTED", "Timer • $display"),
                        startTimerSeconds = sec,
                        timerLabel = label
                    )
                }
                "SET_ALARM" -> {
                    val h = p["hour"]?.toIntOrNull()?.coerceIn(0, 23) ?: 7
                    val m = p["minute"]?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    val label = p["label"]?.ifBlank { "RUAK Alarm" } ?: "RUAK Alarm"
                    val res = app.taskExecutor.setAlarm(h, m, label)
                    ActionExecutionOutcome(feedback = ActionFeedback("EXECUTED", res))
                }
                "CALL_CONTACT" -> {
                    val query = p["query"].orEmpty().ifBlank { p["recipient"].orEmpty() }
                    val res = app.taskExecutor.callOrDial(query, directCall = true)
                    ActionExecutionOutcome(feedback = ActionFeedback("LAUNCHING", res))
                }
                "OPEN_APP" -> {
                    val name = p["appName"].orEmpty().ifBlank { p["app"].orEmpty() }
                    val res = app.taskExecutor.launchApp(name)
                    ActionExecutionOutcome(feedback = ActionFeedback("LAUNCHING", res))
                }
                "CREATE_NOTE" -> {
                    val title = p["title"].orEmpty().trim()
                    val content = p["content"].orEmpty().trim()
                    val finalText = when {
                        title.isNotEmpty() && content.isNotEmpty() && !content.equals(title, true) -> "$title: $content"
                        content.isNotEmpty() -> content
                        else -> title
                    }
                    if (finalText.isNotEmpty()) {
                        app.taskNoteRepository.addTask(finalText)
                        ActionExecutionOutcome(feedback = ActionFeedback("SAVED", "Notes & Checklists"))
                    } else ActionExecutionOutcome()
                }
                "CREATE_ROUTINE" -> {
                    val title = p["title"].orEmpty().trim().ifBlank { "Reminder" }
                    val time = p["time"].orEmpty().trim().ifBlank { "Anytime" }
                    val summary = p["actionSummary"].orEmpty().trim().ifBlank { "Scheduled reminder" }
                    app.routineRepository.addRoutine(title, time, summary)
                    val scheduled = app.taskExecutor.scheduleRoutineNotification(title, time, summary)
                    val note = if (scheduled) "Routine • $time" else "Routine saved"
                    ActionExecutionOutcome(feedback = ActionFeedback("SAVED", note))
                }
                "SAVE_MEMORY" -> {
                    val content = p["content"].orEmpty().trim()
                    val title = p["title"].orEmpty().trim().ifBlank { content.take(36) }
                    val cat = MemoryCategories.normalize(p["category"].orEmpty().ifBlank { "Notes" })
                    val pinned = p["pinned"].equals("true", ignoreCase = true)
                    if (content.isNotEmpty()) {
                        app.memoryRepository.addMemory(cat, title, content, pinned)
                        ActionExecutionOutcome(feedback = ActionFeedback("SAVED", "Memory Vault"))
                    } else ActionExecutionOutcome()
                }
                "WEB_SEARCH" -> {
                    val q = p["query"].orEmpty()
                    app.taskExecutor.openWebSearch(q)
                    ActionExecutionOutcome(feedback = ActionFeedback("LAUNCHING", "Web Search"))
                }
                "OPEN_URL" -> {
                    val url = p["url"].orEmpty()
                    app.taskExecutor.openWebSearch(url)
                    ActionExecutionOutcome(feedback = ActionFeedback("LAUNCHING", "Browser"))
                }
                "SEND_WHATSAPP" -> {
                    val recipient = p["recipient"].orEmpty()
                    val message = p["message"].orEmpty()
                    val res = app.taskExecutor.openWhatsAppDraft(recipient, message)
                    ActionExecutionOutcome(feedback = ActionFeedback("LAUNCHING", res))
                }
                "SEND_SMS" -> {
                    val recipient = p["recipient"].orEmpty()
                    val message = p["message"].orEmpty()
                    val res = app.taskExecutor.openSmsDraft(recipient, message)
                    ActionExecutionOutcome(feedback = ActionFeedback("LAUNCHING", res))
                }
                "SET_VOLUME" -> {
                    val pct = p["levelPercent"]?.toIntOrNull()
                    val dir = p["direction"].orEmpty()
                    val stream = p["stream"].orEmpty().ifBlank { "MEDIA" }
                    val applied = app.taskExecutor.adjustVolume(stream, pct, dir)
                    val sLabel = if (stream.equals("RING", true)) "Ring" else "Media"
                    ActionExecutionOutcome(
                        feedback = ActionFeedback("EXECUTED", "$sLabel Volume $applied%"),
                        telemetryUpdated = true
                    )
                }
                "OPEN_SETTING" -> {
                    val target = p["target"].orEmpty().ifBlank { "SETTINGS" }
                    val res = app.taskExecutor.openSettingsPanel(target)
                    ActionExecutionOutcome(feedback = ActionFeedback("LAUNCHING", res))
                }
                "LOCK_SCREEN" -> {
                    val msg = SystemAccessHelper.lockScreenNow(app)
                    ActionExecutionOutcome(feedback = ActionFeedback("EXECUTED", msg))
                }
                else -> ActionExecutionOutcome()
            }
        }.getOrElse {
            ActionExecutionOutcome(feedback = ActionFeedback("FAILED", "Action unavailable"))
        }
    }
}
