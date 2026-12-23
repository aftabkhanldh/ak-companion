package com.aftabkhan.akcompanion.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.aftabkhan.akcompanion.core.model.PauseSensitivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SpeechController(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var smoothedRms = 0f

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    fun isAvailable(): Boolean = runCatching {
        SpeechRecognizer.isRecognitionAvailable(context)
    }.getOrDefault(false)

    fun startListening(
        localeTag: String,
        pauseSensitivity: PauseSensitivity = PauseSensitivity.BALANCED,
        onResult: (String) -> Unit,
        onError: (errorCode: Int, message: String) -> Unit
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { startListening(localeTag, pauseSensitivity, onResult, onError) }
            return
        }
        if (!isAvailable()) {
            onError(-1, "Voice recognition is unavailable on this device.")
            return
        }
        stop()

        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context.applicationContext) }.getOrNull()
        if (sr == null) {
            onError(-2, "Could not initialize speech recognizer.")
            return
        }
        recognizer = sr

        val silenceMs = when (pauseSensitivity) {
            PauseSensitivity.FAST -> 950L
            PauseSensitivity.BALANCED -> 1500L
            PauseSensitivity.RELAXED -> 2250L
        }

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
            }

            override fun onBeginningOfSpeech() {
                _isListening.value = true
            }

            override fun onRmsChanged(rmsdB: Float) {
                val raw = ((rmsdB + 2f) / 11f).coerceIn(0f, 1f)
                smoothedRms = smoothedRms * 0.55f + raw * 0.45f
                _rmsLevel.value = smoothedRms
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _isListening.value = false
                smoothedRms = 0f
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                _isListening.value = false
                smoothedRms = 0f
                _rmsLevel.value = 0f
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    SpeechRecognizer.ERROR_AUDIO -> "Audio capture failed."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice recognition."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice engine busy — retrying."
                    else -> "Voice input failed."
                }
                onError(error, msg)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                smoothedRms = 0f
                _rmsLevel.value = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim()
                if (!best.isNullOrEmpty()) onResult(best)
                else onError(SpeechRecognizer.ERROR_NO_MATCH, "No speech detected.")
            }

            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, silenceMs)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, (silenceMs * 0.72f).toLong())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        runCatching { sr.startListening(intent) }.onFailure {
            _isListening.value = false
            onError(-3, "Could not start voice recognition.")
        }
    }

    fun stop() {
        _isListening.value = false
        smoothedRms = 0f
        _rmsLevel.value = 0f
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

    fun release() = stop()
}
