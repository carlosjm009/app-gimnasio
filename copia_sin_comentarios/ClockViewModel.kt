package com.migimnasio.ui.clock

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.migimnasio.service.TimerForegroundService
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ClockMode {
    CRONOMETRO,
    CUENTA_ATRAS
}

data class ClockUiState(
    val mode: ClockMode = ClockMode.CRONOMETRO,
    val stopwatchRunning: Boolean = false,
    val stopwatchElapsedMs: Long = 0L,
    val countdownRunning: Boolean = false,
    val countdownFinished: Boolean = false,
    val countdownTotalMs: Long = 60_000L,
    val countdownRemainingMs: Long = 60_000L
)

class ClockViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(ClockUiState())
    val state: StateFlow<ClockUiState> = _state.asStateFlow()

    private var stopwatchAccumulatedMs = 0L
    private var stopwatchStartedAt = 0L
    private var countdownEndAt = 0L

    init {
        viewModelScope.launch {
            while (isActive) {
                updateTimers()
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    fun selectMode(mode: ClockMode) {
        _state.value = _state.value.copy(mode = mode)
    }

    fun toggleStopwatch() {
        val current = _state.value
        if (current.stopwatchRunning) {
            stopwatchAccumulatedMs = current.stopwatchElapsedMs
            _state.value = current.copy(stopwatchRunning = false)
        } else {
            stopwatchStartedAt = SystemClock.elapsedRealtime()
            _state.value = current.copy(stopwatchRunning = true)
        }
    }

    fun resetStopwatch() {
        stopwatchAccumulatedMs = 0L
        _state.value = _state.value.copy(
            stopwatchRunning = false,
            stopwatchElapsedMs = 0L
        )
    }

    fun setCountdown(totalSeconds: Int) {
        if (_state.value.countdownRunning) return
        val duration = totalSeconds.coerceIn(1, MAX_COUNTDOWN_SECONDS) * 1000L
        _state.value = _state.value.copy(
            countdownFinished = false,
            countdownTotalMs = duration,
            countdownRemainingMs = duration
        )
    }

    fun toggleCountdown() {
        val current = _state.value
        if (current.countdownRunning) {
            val remaining = (countdownEndAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            TimerForegroundService.stop(getApplication())
            _state.value = current.copy(
                countdownRunning = false,
                countdownRemainingMs = remaining,
                countdownFinished = remaining == 0L
            )
        } else {
            val remaining = current.countdownRemainingMs
                .takeIf { it > 0L }
                ?: current.countdownTotalMs
            countdownEndAt = SystemClock.elapsedRealtime() + remaining
            TimerForegroundService.start(getApplication(), countdownEndAt)
            _state.value = current.copy(
                countdownRunning = true,
                countdownFinished = false,
                countdownRemainingMs = remaining
            )
        }
    }

    fun resetCountdown() {
        TimerForegroundService.stop(getApplication())
        val total = _state.value.countdownTotalMs
        _state.value = _state.value.copy(
            countdownRunning = false,
            countdownFinished = false,
            countdownRemainingMs = total
        )
    }

    private fun updateTimers() {
        val current = _state.value
        if (current.stopwatchRunning) {
            val elapsed = stopwatchAccumulatedMs +
                (SystemClock.elapsedRealtime() - stopwatchStartedAt)
            _state.value = current.copy(stopwatchElapsedMs = elapsed)
        }
        val updated = _state.value
        if (updated.countdownRunning) {
            val remaining = countdownEndAt - SystemClock.elapsedRealtime()
            if (remaining <= 0L) {
                _state.value = updated.copy(
                    countdownRunning = false,
                    countdownFinished = true,
                    countdownRemainingMs = 0L
                )
            } else {
                _state.value = updated.copy(countdownRemainingMs = remaining)
            }
        }
    }

    private companion object {
        const val TICK_INTERVAL_MS = 50L
        const val MAX_COUNTDOWN_SECONDS = 59 * 60 + 59
    }
}
