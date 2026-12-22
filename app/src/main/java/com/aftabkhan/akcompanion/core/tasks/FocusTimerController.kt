package com.aftabkhan.akcompanion.core.tasks

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FocusTimerState(
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false
) {
    val formatted: String
        get() = "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)
}

class FocusTimerController(private val scope: CoroutineScope) {
    private var job: Job? = null

    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    fun setDuration(seconds: Int) {
        pause()
        _state.value = FocusTimerState(remainingSeconds = seconds.coerceAtLeast(1), isRunning = false)
    }

    fun start(onComplete: () -> Unit = {}) {
        if (_state.value.isRunning) return
        if (_state.value.remainingSeconds <= 0) {
            _state.value = FocusTimerState(25 * 60, false)
        }
        _state.value = _state.value.copy(isRunning = true)
        job?.cancel()
        job = scope.launch {
            while (_state.value.isRunning && _state.value.remainingSeconds > 0) {
                delay(1000L)
                val next = (_state.value.remainingSeconds - 1).coerceAtLeast(0)
                _state.value = _state.value.copy(remainingSeconds = next)
                if (next == 0) {
                    _state.value = _state.value.copy(isRunning = false)
                    onComplete()
                }
            }
        }
    }

    fun pause() {
        job?.cancel()
        job = null
        _state.value = _state.value.copy(isRunning = false)
    }

    fun reset() = setDuration(25 * 60)
}
