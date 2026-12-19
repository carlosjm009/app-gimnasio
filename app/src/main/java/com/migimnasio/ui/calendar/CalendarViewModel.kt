package com.migimnasio.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.migimnasio.data.local.GymDatabase
import com.migimnasio.data.local.WorkoutLogEntity
import com.migimnasio.data.repository.GymRepository
import com.migimnasio.data.repository.WorkoutCalendarSummary
import com.migimnasio.data.storage.PhotoStorageManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/** Estado de la pantalla: mes visible, día elegido y sus datos. */
data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val summary: WorkoutCalendarSummary = WorkoutCalendarSummary(
        month = YearMonth.now(),
        days = emptyList(),
        trainedDays = 0,
        totalSets = 0
    ),
    val selectedDayLogs: List<WorkoutLogEntity> = emptyList()
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GymDatabase.getInstance(application)
    private val repository = GymRepository(
        database.muscleGroupDao(),
        database.exerciseDao(),
        database.workoutLogDao()
    )
    private val photoStorage = PhotoStorageManager(application)
    private val _state = MutableStateFlow(CalendarUiState())
    val state: StateFlow<CalendarUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        load(CalendarUiState().month, CalendarUiState().selectedDate)
    }

    // Acciones de navegación que llama la pantalla.
    fun previousMonth() = changeMonth(_state.value.month.minusMonths(1))

    fun nextMonth() = changeMonth(_state.value.month.plusMonths(1))

    fun goToToday() {
        val today = LocalDate.now()
        changeMonth(YearMonth.from(today), today)
    }

    // Cambia el día y reutiliza el resumen del mes para no volver a consultarlo.
    fun selectDate(date: LocalDate) {
        val current = _state.value
        _state.value = current.copy(selectedDate = date)
        load(current.month, date, current.summary)
    }

    fun photoFile(fileName: String?) = photoStorage.getPhotoFile(fileName)

    /** Recarga resumen y detalle del día; se usa al volver a la pestaña tras registrar o borrar series. */
    fun refresh() {
        val current = _state.value
        load(current.month, current.selectedDate)
    }

    // updateLog y deleteLog modifican la base de datos y después recargan la pantalla.
    fun updateLog(log: WorkoutLogEntity, sets: Int, reps: Int, weightKg: Double?) {
        viewModelScope.launch {
            repository.updateWorkoutLog(log, sets, reps, weightKg)
            load(_state.value.month, _state.value.selectedDate)
        }
    }

    fun deleteLog(log: WorkoutLogEntity) {
        viewModelScope.launch {
            repository.deleteWorkoutLog(log.id)
            load(_state.value.month, _state.value.selectedDate)
        }
    }

    // Mantiene el día elegido si pertenece al nuevo mes; si no, selecciona el día 1.
    private fun changeMonth(month: YearMonth, selectedDate: LocalDate? = null) {
        val current = _state.value
        val date = selectedDate ?: if (YearMonth.from(current.selectedDate) == month) {
            current.selectedDate
        } else {
            month.atDay(1)
        }
        val summary = WorkoutCalendarSummary(month, emptyList(), 0, 0)
        _state.value = current.copy(month = month, selectedDate = date, summary = summary)
        load(month, date, summary)
    }

    // Cancela la carga anterior para que un resultado atrasado no pise al nuevo
    // (por ejemplo, al cambiar de mes muy deprisa).
    private fun load(
        month: YearMonth,
        date: LocalDate,
        retainedSummary: WorkoutCalendarSummary? = null
    ) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val summary = retainedSummary?.takeIf { it.month == month }
                ?: repository.getMonthlySummary(month)
            val logs = repository.getLogsForDate(date)
            if (_state.value.month == month && _state.value.selectedDate == date) {
                _state.value = _state.value.copy(summary = summary, selectedDayLogs = logs)
            }
        }
    }
}

// Casillas de la cuadrícula (semana de lunes a domingo). Los null son huecos antes del día 1
// y después del último; el total siempre es múltiplo de 7.
fun calendarCells(month: YearMonth): List<LocalDate?> {
    val leadingEmptyDays = month.atDay(1).dayOfWeek.value - 1
    val cellCount = ((leadingEmptyDays + month.lengthOfMonth() + 6) / 7) * 7
    return List(cellCount) { index ->
        val dayOfMonth = index - leadingEmptyDays + 1
        if (dayOfMonth in 1..month.lengthOfMonth()) month.atDay(dayOfMonth) else null
    }
}
