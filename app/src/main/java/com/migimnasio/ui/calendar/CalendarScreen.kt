package com.migimnasio.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.migimnasio.data.local.WorkoutLogEntity
import com.migimnasio.ui.components.EditLogDialog
import com.migimnasio.ui.components.PhotoViewer
import com.migimnasio.ui.components.WorkoutLogCard
import com.migimnasio.ui.theme.Blue
import com.migimnasio.ui.theme.Chalk
import com.migimnasio.ui.theme.ChalkDim
import com.migimnasio.ui.theme.Green
import com.migimnasio.ui.theme.Line
import com.migimnasio.ui.theme.Mat2
import com.migimnasio.ui.theme.Mat3
import com.migimnasio.ui.theme.Red
import com.migimnasio.ui.theme.Yellow
import com.migimnasio.data.local.GymDatabase
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SpanishLocale = Locale.forLanguageTag("es-ES")
private val WeekdayLabels = listOf("L", "M", "X", "J", "V", "S", "D")

// Pantalla del calendario: cabecera del mes, resumen, cuadrícula y registros del día elegido.
// Compose: `viewModel()` obtiene el ViewModel y `collectAsStateWithLifecycle` convierte su Flow
// en estado que redibuja la pantalla.
@Composable
fun CalendarScreen(calendarViewModel: CalendarViewModel = viewModel()) {
    val context = LocalContext.current
    val database = remember(context) { GymDatabase.getInstance(context) }
    val state by calendarViewModel.state.collectAsStateWithLifecycle()
    val exerciseFlow = remember(database) { database.exerciseDao().observeAll() }
    val exercises by exerciseFlow
        .collectAsState(initial = emptyList())
    var viewerLog by remember { mutableStateOf<WorkoutLogEntity?>(null) }
    var editLogId by rememberSaveable { mutableStateOf<String?>(null) }
    val dailySummaries = remember(state.summary.days) {
        state.summary.days.associateBy { it.dateKey }
    }

    // LaunchedEffect ejecuta código al entrar en pantalla; con `Unit` como clave no se repite
    // en cada recomposición.
    LaunchedEffect(Unit) { calendarViewModel.refresh() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        MonthHeader(
            month = state.month,
            onPrevious = calendarViewModel::previousMonth,
            onNext = calendarViewModel::nextMonth,
            onToday = calendarViewModel::goToToday
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryChip(
                title = "DÍAS ENTRENADOS",
                value = state.summary.trainedDays.toString(),
                modifier = Modifier.weight(1f)
            )
            SummaryChip(
                title = "SERIES TOTALES",
                value = state.summary.totalSets.toString(),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        CalendarGrid(
            month = state.month,
            selectedDate = state.selectedDate,
            dailySummaries = dailySummaries,
            onSelectDate = calendarViewModel::selectDate
        )
        val dayTotalSets = state.selectedDayLogs.sumOf(WorkoutLogEntity::sets)
        Text(
            "${formatLongDate(state.selectedDate)} · $dayTotalSets ${
                if (dayTotalSets == 1) "serie" else "series"
            }",
            color = Chalk,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp)
        )
        if (state.selectedDayLogs.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Mat2)
            ) {
                Text(
                    "Día de descanso — Sin registros",
                    color = ChalkDim,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            state.selectedDayLogs.forEach { log ->
                val exercise = exercises.firstOrNull { it.id == log.exerciseId }
                WorkoutLogCard(
                    log = log,
                    photo = calendarViewModel.photoFile(exercise?.photoFileName),
                    color = colorForKey(log.colorKey),
                    onPhotoClick = { viewerLog = log },
                    onEdit = { editLogId = log.id },
                    onDelete = { calendarViewModel.deleteLog(log) }
                )
            }
        }
    }

    // Compose: un diálogo se muestra simplemente incluyéndolo cuando hay algo que editar.
    // Kotlin: `?.let` ejecuta el bloque solo si el valor no es null.
    state.selectedDayLogs.firstOrNull { it.id == editLogId }?.let { log ->
        EditLogDialog(
            log = log,
            onDismiss = { editLogId = null },
            onSave = { sets, reps, weightKg ->
                calendarViewModel.updateLog(log, sets, reps, weightKg)
                editLogId = null
            }
        )
    }

    viewerLog?.let { log ->
        val exercise = exercises.firstOrNull { it.id == log.exerciseId }
        val photo = calendarViewModel.photoFile(exercise?.photoFileName)
        if (photo != null) {
            PhotoViewer(
                photo = photo,
                title = log.exerciseName,
                notes = exercise?.machineNotes,
                onDismiss = { viewerLog = null }
            )
        } else {
            viewerLog = null
        }
    }
}

// Flechas para cambiar de mes. El botón "Hoy" solo aparece si estás en otro mes.
@Composable
private fun MonthHeader(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "Mes anterior", tint = Chalk)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", SpanishLocale))
                    .replaceFirstChar { it.uppercase(SpanishLocale) },
                color = Chalk,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (month != YearMonth.now()) {
                TextButton(onClick = onToday) { Text("Hoy", color = Blue) }
            }
        }
        IconButton(onClick = onNext) {
            Icon(Icons.Filled.ChevronRight, contentDescription = "Mes siguiente", tint = Chalk)
        }
    }
}

// Tarjeta pequeña con un título y un número. El parámetro `modifier` permite que quien la usa
// decida su tamaño.
@Composable
private fun SummaryChip(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Mat2),
        shape = RoundedCornerShape(13.dp)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, color = ChalkDim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Chalk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// Cuadrícula hecha con una Column de filas; `chunked(7)` parte las casillas en semanas.
@Composable
private fun CalendarGrid(
    month: YearMonth,
    selectedDate: LocalDate,
    dailySummaries: Map<String, com.migimnasio.data.repository.DailyWorkoutSummary>,
    onSelectDate: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Mat2, RoundedCornerShape(18.dp))
            .padding(9.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            WeekdayLabels.forEach { label ->
                Text(
                    label,
                    color = ChalkDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        calendarCells(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(Modifier.weight(1f).height(48.dp))
                    } else {
                        DayCell(
                            date = date,
                            selected = date == selectedDate,
                            trainedDay = dailySummaries[date.toString()],
                            onClick = { onSelectDate(date) }
                        )
                    }
                }
            }
        }
    }
}

// Una casilla: número del día y hasta cuatro puntos de color ("+" si hay más).
// Fondo azul si está seleccionada; borde si es hoy. `then` añade un Modifier condicional.
@Composable
private fun RowScope.DayCell(
    date: LocalDate,
    selected: Boolean,
    trainedDay: com.migimnasio.data.repository.DailyWorkoutSummary?,
    onClick: () -> Unit
) {
    val isToday = date == LocalDate.now()
    Column(
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .padding(1.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Blue else Color.Transparent)
            .then(
                if (isToday && !selected) Modifier.border(1.dp, Line, RoundedCornerShape(9.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            date.dayOfMonth.toString(),
            color = if (selected) Color.White else Chalk,
            fontSize = 12.sp,
            fontWeight = if (isToday || selected) FontWeight.ExtraBold else FontWeight.Medium
        )
        Row(
            modifier = Modifier.padding(top = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            trainedDay?.colors?.take(4)?.forEach { colorKey ->
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(colorForKey(colorKey))
                )
            }
            if ((trainedDay?.colors?.size ?: 0) > 4) {
                Text("+", color = ChalkDim, fontSize = 7.sp, lineHeight = 7.sp)
            }
        }
    }
}

// Kotlin: `when` también devuelve un valor; `else` cubre el resto de casos.
private fun colorForKey(colorKey: String): Color = when (colorKey) {
    "green" -> Green
    "yellow" -> Yellow
    "red" -> Red
    "purple" -> Color(0xFF9B6BF2)
    "teal" -> Color(0xFF17B8A6)
    else -> Blue
}

// Fecha larga en español. En el patrón, el texto entre comillas simples se escribe tal cual.
private fun formatLongDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", SpanishLocale))
        .replaceFirstChar { it.uppercase(SpanishLocale) }
