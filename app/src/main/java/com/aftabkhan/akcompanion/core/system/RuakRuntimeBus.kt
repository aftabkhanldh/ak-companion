package com.aftabkhan.akcompanion.core.system

import com.aftabkhan.akcompanion.core.model.VoiceState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class WakeEvent(
    val phraseMatched: String,
    val commandAfterWake: String?
)

enum class OverlayAction {
    MIC,
    TORCH,
    LOCK,
    OPEN_APP,
    HIDE_ORB
}

/**
 * Lightweight in-process reactive bus linking ForegroundService, WakeWordEngine,
 * Floating Chrono-Orb Overlay, and AkViewModel with zero Activity leaks.
 */
object RuakRuntimeBus {

    private val _orbVisualState = MutableStateFlow(VoiceState.IDLE)
    val orbVisualState = _orbVisualState.asStateFlow()

    private val _orbAudioLevel = MutableStateFlow(0f)
    val orbAudioLevel = _orbAudioLevel.asStateFlow()

    private val _wakeReady = MutableStateFlow(false)
    val wakeReady = _wakeReady.asStateFlow()

    private val _wakePausedForAppVoice = MutableStateFlow(false)
    val wakePausedForAppVoice = _wakePausedForAppVoice.asStateFlow()

    private val _appInForeground = MutableStateFlow(false)
    val appInForeground = _appInForeground.asStateFlow()

    private val _wakeEvents = MutableSharedFlow<WakeEvent>(extraBufferCapacity = 8)
    val wakeEvents = _wakeEvents.asSharedFlow()

    private val _overlayActionEvents = MutableSharedFlow<OverlayAction>(extraBufferCapacity = 8)
    val overlayActionEvents = _overlayActionEvents.asSharedFlow()

    fun setOrbState(state: VoiceState) {
        _orbVisualState.value = state
    }

    fun setOrbAudioLevel(level: Float) {
        _orbAudioLevel.value = level.coerceIn(0f, 1f)
    }

    fun setWakeReady(ready: Boolean) {
        _wakeReady.value = ready
    }

    fun setWakePausedForAppVoice(paused: Boolean) {
        _wakePausedForAppVoice.value = paused
    }

    fun setAppInForeground(foreground: Boolean) {
        _appInForeground.value = foreground
    }

    fun emitWake(phraseMatched: String, commandAfterWake: String?) {
        _wakeEvents.tryEmit(WakeEvent(phraseMatched, commandAfterWake))
    }

    fun emitOverlayAction(action: OverlayAction) {
        _overlayActionEvents.tryEmit(action)
    }
}
