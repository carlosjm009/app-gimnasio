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

// Kotlin: un `enum class` es un tipo con un conjunto cerrado de valores.
enum class ClockMode {
    CRONOMETRO,
    CUENTA_ATRAS
}

/** Todo lo que la pantalla del reloj necesita para dibujarse. */
data class ClockUiState(
    val mode: ClockMode = ClockMode.CRONOMETRO,
    val stopwatchRunning: Boolean = false,
    val stopwatchElapsedMs: Long = 0L,
    val countdownRunning: Boolean = false,
    val countdownFinished: Boolean = false,
    val countdownTotalMs: Long = 60_000L,
    val countdownRemainingMs: Long = 60_000L
)

/**
 * Compose y arquitectura: un ViewModel guarda el estado y la lógica, y sobrevive a los giros
 * de pantalla. La interfaz observa el estado y envía eventos llamando a funciones.
 */
class ClockViewModel(application: Application) : AndroidViewModel(application) {
    // `_state` es privado y modificable; `state` es la versión pública de solo lectura.
    // Para cambiarlo se crea una copia con `copy(...)`.
    private val _state = MutableStateFlow(ClockUiState())
    val state: StateFlow<ClockUiState> = _state.asStateFlow()

    private var stopwatchAccumulatedMs = 0L
    private var stopwatchStartedAt = 0L
    private var countdownEndAt = 0L

    // `init` se ejecuta al crear el objeto. Lanza una corrutina que actualiza los tiempos
    // cada 50 ms; `viewModelScope` la cancela cuando el ViewModel se destruye.
    // `delay` pausa la corrutina sin bloquear la interfaz.
    init {
        viewModelScope.launch {
            while (isActive) {
                updateTimers()
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    // Cambia entre cronómetro y cuenta atrás.
    fun selectMode(mode: ClockMode) {
        _state.value = _state.value.copy(mode = mode)
    }

    // Al pausar guarda lo acumulado; al reanudar anota el nuevo instante de inicio.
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

    // Pone el cronómetro a cero.
    fun resetStopwatch() {
        stopwatchAccumulatedMs = 0L
        _state.value = _state.value.copy(
            stopwatchRunning = false,
            stopwatchElapsedMs = 0L
        )
    }

    // Fija la duración (entre 1 s y 59:59). Se ignora si está en marcha.
    fun setCountdown(totalSeconds: Int) {
        if (_state.value.countdownRunning) return
        val duration = totalSeconds.coerceIn(1, MAX_COUNTDOWN_SECONDS) * 1000L
        _state.value = _state.value.copy(
            countdownFinished = false,
            countdownTotalMs = duration,
            countdownRemainingMs = duration
        )
    }

    // Al iniciar calcula el instante en que debe terminar y arranca el servicio con ese dato.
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

    // Para el servicio y recupera la duración completa.
    fun resetCountdown() {
        TimerForegroundService.stop(getApplication())
        val total = _state.value.countdownTotalMs
        _state.value = _state.value.copy(
            countdownRunning = false,
            countdownFinished = false,
            countdownRemainingMs = total
        )
    }

    // Se llama al tocar la pantalla cuando la cuenta atrás ha terminado: silencia el aviso
    // (sonido y vibración del servicio), detiene la animación y vuelve a la duración inicial.
    fun dismissFinishedAlert() {
        if (_state.value.countdownFinished) resetCountdown()
    }

    // Recalcula ambos relojes restando instantes, en lugar de sumar 50 ms cada vez.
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
