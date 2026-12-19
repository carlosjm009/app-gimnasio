package com.migimnasio.ui.clock

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import com.migimnasio.R
import com.migimnasio.ui.theme.BebasNeue
import com.migimnasio.ui.theme.Blue
import com.migimnasio.ui.theme.Chalk
import com.migimnasio.ui.theme.ChalkDim
import com.migimnasio.ui.theme.Inter
import com.migimnasio.ui.theme.Mat2
import com.migimnasio.ui.theme.Mat3
import com.migimnasio.ui.theme.Red
import com.migimnasio.ui.theme.Yellow

// Duraciones rápidas de descanso, en segundos.
private val Presets = listOf(30, 60, 90, 120, 180)

// Pantalla del reloj: selector de modo y, debajo, cronómetro o cuenta atrás.
@Composable
fun ClockScreen(clockViewModel: ClockViewModel = viewModel()) {
    val state by clockViewModel.state.collectAsState()
    val context = LocalContext.current
    var notificationsDenied by remember { mutableStateOf(false) }
    // Pide el permiso de notificaciones (obligatorio desde Android 13). El bloque final recibe
    // la respuesta; la cuenta atrás arranca tanto si se concede como si no.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsDenied = !granted
        clockViewModel.toggleCountdown()
    }
    val onCountdownToggle = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (!state.countdownRunning && needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            clockViewModel.toggleCountdown()
        }
    }
    // Mientras suena el aviso de fin, tocar cualquier parte libre de la pantalla lo silencia.
    // Sin efecto visual (indication = null); los botones siguen funcionando con normalidad.
    val dismissInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .clickable(
                interactionSource = dismissInteraction,
                indication = null,
                enabled = state.countdownFinished
            ) { clockViewModel.dismissFinishedAlert() }
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ModeSelector(selected = state.mode, onSelect = clockViewModel::selectMode)
        Spacer(Modifier.height(18.dp))
        when (state.mode) {
            ClockMode.CRONOMETRO -> StopwatchPanel(state, clockViewModel)
            ClockMode.CUENTA_ATRAS -> CountdownPanel(
                state,
                clockViewModel,
                onCountdownToggle,
                notificationsDenied
            )
        }
    }
}

// Dos botones en una fila. No guarda estado: recibe el modo elegido y avisa con `onSelect`.
@Composable
private fun ModeSelector(selected: ClockMode, onSelect: (ClockMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Mat2, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ModeButton(
            label = stringResource(R.string.cronometro),
            active = selected == ClockMode.CRONOMETRO,
            activeColor = Blue,
            modifier = Modifier.weight(1f)
        ) { onSelect(ClockMode.CRONOMETRO) }
        ModeButton(
            label = stringResource(R.string.cuenta_atras),
            active = selected == ClockMode.CUENTA_ATRAS,
            activeColor = Yellow,
            modifier = Modifier.weight(1f)
        ) { onSelect(ClockMode.CUENTA_ATRAS) }
    }
}

// Botón reutilizable con un punto de color. La lambda `onClick` va la última para poder
// escribirla fuera de los paréntesis al llamar a la función.
@Composable
private fun ModeButton(
    label: String,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        colors = ButtonDefaults.textButtonColors(
            containerColor = if (active) Mat3 else Color.Transparent,
            contentColor = if (active) activeColor else ChalkDim
        )
    ) {
        Box(
            Modifier
                .padding(end = 8.dp)
                .size(8.dp)
                .background(activeColor.copy(alpha = if (active) 1f else 0.5f), CircleShape)
        )
        Text(label, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

// Cronómetro: anillo con el tiempo, texto de estado y controles.
// "tnum" da a todas las cifras el mismo ancho para que los números no bailen.
@Composable
private fun StopwatchPanel(state: ClockUiState, viewModel: ClockViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TimerRing(progress = stopwatchProgress(state.stopwatchElapsedMs), color = Blue) {
            Text(
                text = TimerFormats.formatStopwatch(state.stopwatchElapsedMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontFamily = BebasNeue,
                fontSize = 52.sp,
                color = Chalk,
                letterSpacing = 1.sp
            )
            Text(
                text = when {
                    state.stopwatchRunning -> "EN MARCHA"
                    state.stopwatchElapsedMs > 0L -> "EN PAUSA"
                    else -> "PARADO"
                },
                color = ChalkDim,
                fontFamily = Inter,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp
            )
        }
        ControlsRow(
            running = state.stopwatchRunning,
            onToggle = viewModel::toggleStopwatch,
            onReset = viewModel::resetStopwatch
        )
    }
}

// Cuenta atrás: anillo (azul, amarillo al 50 % y rojo al 20 %), duraciones rápidas,
// ajuste de minutos y segundos, y controles.
@Composable
private fun CountdownPanel(
    state: ClockUiState,
    viewModel: ClockViewModel,
    onToggle: () -> Unit,
    notificationsDenied: Boolean
) {
    val progress = if (state.countdownTotalMs == 0L) 0f else {
        (state.countdownRemainingMs.toFloat() / state.countdownTotalMs).coerceIn(0f, 1f)
    }
    val ringColor = when {
        state.countdownFinished || progress <= 0.2f -> Red
        progress <= 0.5f -> Yellow
        else -> Blue
    }
    // Compose: animación que se repite; hace latir el reloj al terminar el tiempo.
    val pulse = rememberInfiniteTransition(label = "timer-pulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (state.countdownFinished) 1.035f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "timer-pulse-scale"
    )
    var minutes by remember { mutableStateOf("1") }
    var seconds by remember { mutableStateOf("0") }
    val currentMinutes = (state.countdownTotalMs / 60_000L).toInt()
    val currentSeconds = (state.countdownTotalMs / 1_000L % 60L).toInt()
    // Se vuelve a ejecutar cada vez que cambia la clave (la duración) y sincroniza los campos.
    LaunchedEffect(state.countdownTotalMs) {
        minutes = currentMinutes.toString()
        seconds = currentSeconds.toString()
    }

    Column(
        modifier = Modifier.scale(if (state.countdownFinished) pulseScale else 1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TimerRing(progress = progress, color = ringColor) {
            Text(
                text = if (state.countdownFinished) "¡TIEMPO!" else
                    TimerFormats.formatCountdown(state.countdownRemainingMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontFamily = BebasNeue,
                fontSize = 56.sp,
                color = Chalk,
                letterSpacing = 1.sp
            )
            Text(
                text = when {
                    state.countdownFinished -> "DESCANSO TERMINADO"
                    state.countdownRunning -> "EN MARCHA"
                    state.countdownRemainingMs < state.countdownTotalMs -> "EN PAUSA"
                    else -> "LISTO"
                },
                color = ChalkDim,
                fontFamily = Inter,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            Presets.forEach { preset ->
                TextButton(
                    onClick = { viewModel.setCountdown(preset) },
                    enabled = !state.countdownRunning,
                    modifier = Modifier
                        .background(Mat2, CircleShape)
                        .padding(horizontal = 2.dp)
                ) {
                    Text(
                        text = TimerFormats.formatPreset(preset),
                        color = Chalk,
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Stepper(
                label = "min",
                value = minutes,
                enabled = !state.countdownRunning,
                onValueChange = { input ->
                    minutes = input.filter(Char::isDigit).take(2)
                    val min = minutes.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    viewModel.setCountdown(min * 60 + currentSeconds)
                },
                onStep = { direction ->
                    val min = (currentMinutes + direction).coerceIn(0, 59)
                    minutes = min.toString()
                    viewModel.setCountdown(min * 60 + currentSeconds)
                }
            )
            Stepper(
                label = "seg",
                value = seconds,
                enabled = !state.countdownRunning,
                onValueChange = { input ->
                    seconds = input.filter(Char::isDigit).take(2)
                    val sec = seconds.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    viewModel.setCountdown(currentMinutes * 60 + sec)
                },
                onStep = { direction ->
                    val sec = (currentSeconds + direction * 5).coerceIn(0, 59)
                    seconds = sec.toString()
                    viewModel.setCountdown(currentMinutes * 60 + sec)
                }
            )
        }
        Spacer(Modifier.height(20.dp))
        ControlsRow(
            running = state.countdownRunning,
            onToggle = onToggle,
            onReset = viewModel::resetCountdown
        )
        if (state.countdownFinished) {
            Text(
                "Toca la pantalla para silenciar",
                color = ChalkDim,
                fontFamily = Inter,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (notificationsDenied) {
            Text(
                "Sin permiso de notificaciones, el temporizador puede no mostrarse en segundo plano.",
                color = ChalkDim,
                fontFamily = Inter,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// Campo numérico con botones − y +. `onStep` recibe -1 o 1; quien lo usa decide cuánto suma.
@Composable
private fun Stepper(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onStep: (Int) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier
                .background(Mat2, RoundedCornerShape(13.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onStep(-1) }, enabled = enabled, modifier = Modifier.size(34.dp)) {
                Text("−", color = ChalkDim, fontSize = 18.sp)
            }
            TextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                modifier = Modifier.width(68.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = Chalk,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )
            IconButton(onClick = { onStep(1) }, enabled = enabled, modifier = Modifier.size(34.dp)) {
                Text("+", color = ChalkDim, fontSize = 18.sp)
            }
        }
        Text(
            label.uppercase(),
            color = ChalkDim,
            fontFamily = Inter,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// Botones de reiniciar y de iniciar o pausar; el icono y el color dependen de `running`.
@Composable
private fun ControlsRow(
    running: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onReset,
            modifier = Modifier
                .size(52.dp)
                .background(Mat2, CircleShape)
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.reiniciar), tint = ChalkDim)
        }
        Spacer(Modifier.width(16.dp))
        Button(
            onClick = onToggle,
            modifier = Modifier.size(78.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (running) Yellow else Blue,
                contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
        ) {
            Icon(
                imageVector = if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (running) stringResource(R.string.pausar) else stringResource(R.string.iniciar),
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

// Anillo de progreso dibujado a mano con Canvas: un círculo de fondo y un arco encima.
// -90 grados es la posición de las 12. `content` es interfaz que se coloca en el centro.
@Composable
private fun TimerRing(
    progress: Float,
    color: Color,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(250.dp)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(7.dp)) {
            val strokeWidth = 14.dp.toPx()
            drawArc(
                color = Mat3,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            content()
        }
    }
}

// El anillo del cronómetro da una vuelta por minuto (`rem` es el resto de la división).
private fun stopwatchProgress(milliseconds: Long): Float =
    milliseconds.coerceAtLeast(0L).rem(60_000L) / 60_000f

// Kotlin: `object` crea una única instancia; `internal` la hace visible solo en este módulo
// (así se puede probar en los tests).
internal object TimerFormats {
    fun formatStopwatch(milliseconds: Long): String {
        val totalTenths = milliseconds.coerceAtLeast(0L) / 100L
        val minutes = totalTenths / 600L
        val seconds = totalTenths % 600L / 10L
        val tenths = totalTenths % 10L
        return "%02d:%02d.%d".format(minutes, seconds, tenths)
    }

    fun formatCountdown(milliseconds: Long): String {
        val totalSeconds = (milliseconds.coerceAtLeast(0L) + 500L) / 1000L
        return "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
    }

    fun formatPreset(totalSeconds: Int): String =
        if (totalSeconds < 60) "${totalSeconds}s"
        else "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
