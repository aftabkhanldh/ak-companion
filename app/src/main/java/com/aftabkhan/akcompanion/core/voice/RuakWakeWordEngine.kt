package com.aftabkhan.akcompanion.core.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.aftabkhan.akcompanion.core.system.RuakRuntimeBus
import java.util.Locale

data class WakeMatch(
    val phraseMatched: String,
    val commandAfterWake: String?
)

/**
 * Always-on partial-result wake word listener supporting fuzzy phonetic matching
 * in BOTH Latin and Devanagari scripts across 4 wake phrase groups:
 *   1. Oye RUAK
 *   2. Oye AK
 *   3. Oye Bro
 *   4. Oye Sun Raha Hai
 * Automatically pauses during TTS/STT playback or active phone calls and uses clean 450ms-800ms backoff.
 */
class RuakWakeWordEngine(
    private val context: Context,
    private val onWakeDetected: (WakeMatch) -> Unit
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    @Volatile private var running = false
    private var sessionHandled = false
    private var errorStreak = 0

    private val restartRunnable = Runnable {
        if (!running) return@Runnable
        if (shouldPause()) {
            scheduleRestart(1500L)
            return@Runnable
        }
        startSingleSession()
    }

    fun start() {
        if (running) return
        if (!hasMicPermission()) {
            RuakRuntimeBus.setWakeReady(false)
            return
        }
        running = true
        errorStreak = 0
        RuakRuntimeBus.setWakeReady(true)
        mainHandler.post(restartRunnable)
    }

    fun stop() {
        running = false
        RuakRuntimeBus.setWakeReady(false)
        mainHandler.removeCallbacks(restartRunnable)
        destroyRecognizer()
    }

    fun pauseTemporarily(resumeAfterMs: Long = 1200L) {
        if (!running) return
        mainHandler.removeCallbacks(restartRunnable)
        destroyRecognizer()
        scheduleRestart(resumeAfterMs)
    }

    private fun scheduleRestart(delayMs: Long) {
        if (!running) return
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun shouldPause(): Boolean {
        if (!hasMicPermission()) return true
        if (RuakRuntimeBus.wakePausedForAppVoice.value) return true
        val am = runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
        val mode = runCatching { am?.mode ?: AudioManager.MODE_NORMAL }.getOrDefault(AudioManager.MODE_NORMAL)
        return mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
    }

    private fun hasMicPermission(): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    private fun startSingleSession() {
        if (!running || shouldPause()) return
        val available = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        if (!available) {
            scheduleRestart(2500L)
            return
        }

        destroyRecognizer()
        sessionHandled = false

        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context.applicationContext) }.getOrNull()
        if (sr == null) {
            scheduleRestart(1200L)
            return
        }
        recognizer = sr

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit

            override fun onPartialResults(partialResults: Bundle?) {
                if (sessionHandled || !running) return
                val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                for (candidate in list) {
                    val hit = matchWakePhrase(candidate)
                    if (hit != null) {
                        sessionHandled = true
                        errorStreak = 0
                        destroyRecognizer()
                        // Brief pause while wake command / active STT executes
                        scheduleRestart(2600L)
                        onWakeDetected(hit)
                        return
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (sessionHandled || !running) {
                    scheduleRestart(480L)
                    return
                }
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                for (candidate in list) {
                    val hit = matchWakePhrase(candidate)
                    if (hit != null) {
                        sessionHandled = true
                        errorStreak = 0
                        destroyRecognizer()
                        scheduleRestart(2600L)
                        onWakeDetected(hit)
                        return
                    }
                }
                errorStreak = 0
                scheduleRestart(450L)
            }

            override fun onError(error: Int) {
                if (!running || sessionHandled) return
                val delayMs = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        errorStreak = 0
                        450L
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 800L
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        stop()
                        return
                    }
                    else -> {
                        errorStreak = (errorStreak + 1).coerceAtMost(6)
                        (550L + errorStreak * 150L).coerceAtMost(1600L)
                    }
                }
                scheduleRestart(delayMs)
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 750L)
        }

        runCatching { sr.startListening(intent) }.onFailure {
            scheduleRestart(800L)
        }
    }

    private fun destroyRecognizer() {
        val r = recognizer
        recognizer = null
        if (r != null) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                runCatching { r.stopListening() }
                runCatching { r.cancel() }
                runCatching { r.destroy() }
            } else {
                mainHandler.post {
                    runCatching { r.stopListening() }
                    runCatching { r.cancel() }
                    runCatching { r.destroy() }
                }
            }
        }
    }

    companion object {
        // Ordered longest-first so "oye sun raha hai kya" matches before "oye sun"
        private val WAKE_PATTERNS: List<Pair<String, Regex>> = listOf(
            "Oye Sun Raha Hai" to Regex(
                "^(?:oye|oy|o\\s*ye|hey|ओये|ओए|हे)?\\s*(?:sun\\s*raha\\s*hai\\s*kya|sun\\s*raha\\s*hai|sun\\s*rahe\\s*ho|oye\\s*sun|सुन\\s*रहा\\s*है\\s*क्या|सुन\\s*रहा\\s*है|सुन\\s*रहे\\s*हो|ओये\\s*सुन|ओए\\s*सुन)(?:[,:.!?\\s]+|$)",
                RegexOption.IGNORE_CASE
            ),
            "Oye RUAK" to Regex(
                "^(?:(?:oye|oy|o\\s*ye|hey|sun|arre|ओये|ओए|हे|सुन|अरे)\\s+)?(?:ruak|ruwak|ruhaak|ruhak|roopak|ruvak|rock|रुआक|रुवाक|रुहाक|रॉक|रूक)(?:[,:.!?\\s]+|$)",
                RegexOption.IGNORE_CASE
            ),
            "Oye AK" to Regex(
                "^(?:oye|oy|o\\s*ye|hey|sun|ओये|ओए|हे|सुन)\\s+(?:a\\.?\\s*k\\.?|ak|ek|aake|ए\\.?\\s*के\\.?|एके|एक|आके)(?:[,:.!?\\s]+|$)",
                RegexOption.IGNORE_CASE
            ),
            "Oye Bro" to Regex(
                "^(?:(?:oye|oy|o\\s*ye|hey|sun|ओये|ओए|हे|सुन)\\s+)?(?:bro|bhai|ब्रो|भाई)(?:[,:.!?\\s]+|$)",
                RegexOption.IGNORE_CASE
            )
        )

        fun matchWakePhrase(rawInput: String): WakeMatch? {
            val cleaned = rawInput.trim().replace(Regex("\\s{2,}"), " ")
            if (cleaned.isEmpty()) return null
            // Avoid accidentally triggering on bare common English words like "rock" without wake prefix
            val lower = cleaned.lowercase(Locale.ROOT)
            if (lower == "rock") return null

            for ((label, regex) in WAKE_PATTERNS) {
                val match = regex.find(cleaned)
                if (match != null) {
                    val matchedText = match.value.trim()
                    if (matchedText.equals("rock", ignoreCase = true)) continue
                    val remainder = cleaned.substring(match.range.last + 1)
                        .trim()
                        .trimStart(',', ':', '.', '!', '?', '-', ' ')
                        .trim()
                    return WakeMatch(
                        phraseMatched = label,
                        commandAfterWake = remainder.ifBlank { null }
                    )
                }
            }
            return null
        }

        fun instantWakeReply(): Pair<String, String> {
            val options = listOf(
                "Haan bol bhai." to "हाँ बोल भाई।",
                "Haan Aftab, sun raha hoon." to "हाँ अफ़ताब, सुन रहा हूँ।",
                "Bol bro, kya scene hai?" to "बोल ब्रो, क्या सीन है?",
                "Sun raha hoon, bol." to "सुन रहा हूँ, बोल।"
            )
            return options[(System.currentTimeMillis() / 100L).toInt().mod(options.size)]
        }
    }
}
