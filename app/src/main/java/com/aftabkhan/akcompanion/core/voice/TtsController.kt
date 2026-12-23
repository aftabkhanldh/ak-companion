package com.aftabkhan.akcompanion.core.voice

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.aftabkhan.akcompanion.core.ai.AiResponseParser
import com.aftabkhan.akcompanion.core.model.DeviceVoiceInfo
import com.aftabkhan.akcompanion.core.model.VoiceConfig
import com.aftabkhan.akcompanion.core.model.VoiceTone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Upgraded Native Neural TTS:
 * Explicitly initializes com.google.android.tts first (bypassing robotic OEM engines),
 * ranks Google Neural Network hi-IN voices at top, exposes full DeviceVoiceInfo list for Voice Lab,
 * and applies clean neutral speed=0.98x / pitch=1.00 defaults.
 */
class TtsController(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var triedDefaultFallback = false
    private var tts: TextToSpeech? = runCatching {
        TextToSpeech(appContext, this, GOOGLE_TTS_PKG)
    }.getOrElse {
        triedDefaultFallback = true
        runCatching { TextToSpeech(appContext, this) }.getOrNull()
    }
    private var ready = false
    private var lastAppliedVoiceKey: String = ""
    private var onCompleteCallback: (() -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _selectedVoiceName = MutableStateFlow("")
    val selectedVoiceName: StateFlow<String> = _selectedVoiceName.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<DeviceVoiceInfo>>(emptyList())
    val availableVoices: StateFlow<List<DeviceVoiceInfo>> = _availableVoices.asStateFlow()

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            if (!triedDefaultFallback) {
                triedDefaultFallback = true
                runCatching { tts?.shutdown() }
                tts = runCatching { TextToSpeech(appContext, this) }.getOrNull()
                return
            }
            ready = false
            return
        }
        ready = true
        runCatching {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) = finishUtterance()

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) = finishUtterance()

                override fun onError(utteranceId: String?, errorCode: Int) = finishUtterance()
            })
            refreshDeviceVoices("hi-IN")
            selectBestVoice("hi-IN", "")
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

    fun refreshDeviceVoices(localeTag: String) {
        val engine = tts ?: return
        val candidates = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val hiAndEn = candidates.filter { v ->
            val lang = v.locale?.language?.lowercase(Locale.ROOT).orEmpty()
            val country = v.locale?.country?.uppercase(Locale.ROOT).orEmpty()
            lang == "hi" || (lang == "en" && country == "IN")
        }
        val ranked = rankVoices(hiAndEn, localeTag).take(16).map { v ->
            val netTag = if (v.isNetworkConnectionRequired) "Neural Net" else "Local"
            val qTag = when {
                v.quality >= Voice.QUALITY_VERY_HIGH -> "HD+"
                v.quality >= Voice.QUALITY_HIGH -> "HD"
                else -> "Std"
            }
            val niceLocale = v.locale?.toLanguageTag().orEmpty()
            val shortName = v.name
                .replace("-network", "", true)
                .replace("-local", "", true)
                .replace("hi-in-x-", "HI-", true)
                .replace("en-in-x-", "EN-", true)
                .uppercase(Locale.ROOT)
                .take(14)
            DeviceVoiceInfo(
                id = v.name,
                displayLabel = "$shortName • $netTag $qTag",
                localeTag = niceLocale,
                isNetwork = v.isNetworkConnectionRequired,
                quality = v.quality
            )
        }
        _availableVoices.value = ranked
    }

    private fun rankVoices(voices: List<Voice>, localeTag: String): List<Voice> {
        val desired = Locale.forLanguageTag(localeTag)
        val desiredLang = desired.language.lowercase(Locale.ROOT)
        val desiredCountry = desired.country.uppercase(Locale.ROOT)
        return voices.sortedWith(
            compareByDescending<Voice> { it.locale?.language?.equals(desiredLang, true) == true }
                .thenByDescending { it.locale?.country?.equals(desiredCountry, true) == true }
                .thenByDescending { it.isNetworkConnectionRequired }
                .thenByDescending { it.quality }
                .thenByDescending {
                    val n = it.name.lowercase(Locale.ROOT)
                    n.contains("network") || n.contains("google") || n.contains("hid") || n.contains("hie")
                }
        )
    }

    fun selectBestVoice(localeTag: String, preferredVoiceName: String = "") {
        val engine = tts ?: return
        val desired = Locale.forLanguageTag(localeTag)
        val candidates = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())

        val exactPreferred = if (preferredVoiceName.isNotBlank()) {
            candidates.firstOrNull { it.name == preferredVoiceName }
        } else null

        val chosen: Voice? = exactPreferred ?: rankVoices(
            candidates.filter { it.locale?.language?.equals(desired.language, true) == true },
            localeTag
        ).firstOrNull()

        if (chosen != null) {
            runCatching {
                engine.voice = chosen
                _selectedVoiceName.value = chosen.name
                lastAppliedVoiceKey = "$localeTag|$preferredVoiceName"
                return
            }
        }

        val res = runCatching { engine.setLanguage(desired) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            runCatching { engine.setLanguage(Locale("en", "IN")) }
        }
        lastAppliedVoiceKey = "$localeTag|$preferredVoiceName"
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

        val key = "${config.localeTag}|${config.preferredDeviceVoice}"
        if (lastAppliedVoiceKey != key) {
            refreshDeviceVoices(config.localeTag)
            selectBestVoice(config.localeTag, config.preferredDeviceVoice)
        }

        runCatching {
            engine.setSpeechRate(config.speed.coerceIn(0.75f, 1.50f))
            engine.setPitch((config.pitch + config.tone.pitchShift).coerceIn(0.65f, 1.38f))
            val params = Bundle().apply {
                putFloat(
                    TextToSpeech.Engine.KEY_PARAM_VOLUME,
                    if (config.tone == VoiceTone.WHISPER) 0.72f else 1.0f
                )
            }
            onCompleteCallback = onDone
            _isSpeaking.value = true
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
        }.onFailure {
            finishUtterance()
        }
    }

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

    companion object {
        private const val GOOGLE_TTS_PKG = "com.google.android.tts"
    }
}
