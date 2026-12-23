package com.aftabkhan.akcompanion.core.voice

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.aftabkhan.akcompanion.core.ai.AiResponseParser
import com.aftabkhan.akcompanion.core.model.VoiceConfig
import com.aftabkhan.akcompanion.core.model.VoiceTone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class TtsController(context: Context) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = runCatching { TextToSpeech(context.applicationContext, this) }.getOrNull()
    private var ready = false
    private var lastAppliedLocaleTag: String = ""
    private var onCompleteCallback: (() -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _selectedVoiceName = MutableStateFlow("")
    val selectedVoiceName: StateFlow<String> = _selectedVoiceName.asStateFlow()

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (!ready) return
        runCatching {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    finishUtterance()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    finishUtterance()
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    finishUtterance()
                }
            })
            selectBestVoice("hi-IN")
        }
    }

    private fun finishUtterance() {
        _isSpeaking.value = false
        val cb = onCompleteCallback
        onCompleteCallback = null
        if (cb != null) {
            mainHandler.post { cb.invoke() }
        }
    }

    fun selectBestVoice(localeTag: String) {
        val engine = tts ?: return
        val desired = Locale.forLanguageTag(localeTag)
        val desiredLang = desired.language.lowercase(Locale.ROOT)
        val desiredCountry = desired.country.uppercase(Locale.ROOT)

        val candidates = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val matching = candidates.filter { v ->
            v.locale?.language?.equals(desiredLang, ignoreCase = true) == true
        }

        val best: Voice? = matching
            .sortedWith(
                compareByDescending<Voice> { it.locale?.country?.equals(desiredCountry, ignoreCase = true) == true }
                    .thenByDescending { it.quality }
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenByDescending {
                        val n = it.name.lowercase(Locale.ROOT)
                        n.contains("ind") || n.contains("hin") || n.contains("neural") || n.contains("network")
                    }
            )
            .firstOrNull()

        if (best != null) {
            runCatching {
                engine.voice = best
                _selectedVoiceName.value = best.name
                lastAppliedLocaleTag = localeTag
                return
            }
        }

        val res = runCatching { engine.setLanguage(desired) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            runCatching { engine.setLanguage(Locale("en", "IN")) }
        }
        lastAppliedLocaleTag = localeTag
    }

    fun speak(
        displayReply: String,
        spokenText: String?,
        config: VoiceConfig,
        onDone: (() -> Unit)? = null
    ) {
        val engine = tts
        val rawToSpeak = if (config.localeTag.startsWith("hi", ignoreCase = true) && !spokenText.isNullOrBlank()) {
            spokenText
        } else {
            displayReply
        }
        val cleanText = AiResponseParser.stripForSpeech(rawToSpeak)
        if (!ready || engine == null || cleanText.isBlank()) {
            onDone?.invoke()
            return
        }

        if (lastAppliedLocaleTag != config.localeTag) {
            selectBestVoice(config.localeTag)
        }
        runCatching {
            engine.setSpeechRate(config.speed.coerceIn(0.75f, 1.50f))
            engine.setPitch((config.pitch + config.tone.pitchShift).coerceIn(0.65f, 1.38f))

            val params = Bundle().apply {
                if (config.tone == VoiceTone.WHISPER) {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.72f)
                } else {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                }
            }

            onCompleteCallback = onDone
            _isSpeaking.value = true
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
        }.onFailure {
            finishUtterance()
        }
    }

    // Legacy single-string helper
    fun speak(text: String, config: VoiceConfig, onDone: (() -> Unit)? = null) =
        speak(displayReply = text, spokenText = text, config = config, onDone = onDone)

    fun stop() {
        _isSpeaking.value = false
        onCompleteCallback = null
        runCatching { tts?.stop() }
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
