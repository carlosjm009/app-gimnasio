package com.migimnasio.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.migimnasio.R
import com.migimnasio.ui.calendar.CalendarScreen
import com.migimnasio.ui.clock.ClockScreen
import com.migimnasio.ui.components.GymTopBar
import com.migimnasio.ui.components.appBackground
import com.migimnasio.ui.exercises.ExercisesScreen
import com.migimnasio.ui.settings.SettingsDialog
import com.migimnasio.ui.theme.Blue
import com.migimnasio.ui.theme.Chalk
import com.migimnasio.ui.theme.ChalkDim
import com.migimnasio.ui.theme.Inter
import com.migimnasio.ui.theme.Line
import com.migimnasio.ui.theme.Mat2
import com.migimnasio.ui.theme.Mat3

// Las tres pestañas. Cada valor del enum lleva su texto (recurso de strings.xml) y su icono.
enum class MainTab(val labelRes: Int, val icon: ImageVector) {
    Reloj(R.string.tab_reloj, Icons.Outlined.Timer),
    Ejercicios(R.string.tab_ejercicios, Icons.Outlined.FitnessCenter),
    Calendario(R.string.tab_calendario, Icons.Outlined.CalendarMonth)
}

// Compose: `@Composable` marca una función que dibuja interfaz. Cuando cambia un estado que
// lee, se vuelve a ejecutar (recomposición).
// `remember` conserva un valor entre recomposiciones; `rememberSaveable` también al girar la
// pantalla. `by` permite usar el estado como una variable normal.
@Composable
fun MainScreen() {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var settingsVisible by rememberSaveable { mutableStateOf(false) }
    val tabs = MainTab.entries
    val selected = tabs[selectedIndex]

    Box(modifier = Modifier.fillMaxSize().appBackground()) {
        // Scaffold: estructura típica con barra superior, barra inferior y contenido.
        // `innerPadding` es el espacio que ocupan las barras. Crossfade funde una pestaña con otra.
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                GymTopBar(onSettingsClick = { settingsVisible = true })
            },
            bottomBar = {
                GymBottomBar(
                    tabs = tabs,
                    selected = selected,
                    onSelect = { selectedIndex = it.ordinal }
                )
            }
        ) { innerPadding ->
            Crossfade(
                targetState = selected,
                animationSpec = tween(durationMillis = 180),
                label = "main-tab",
                modifier = Modifier.padding(innerPadding).fillMaxSize()
            ) { tab ->
                when (tab) {
                    MainTab.Reloj -> ClockScreen()
                    MainTab.Ejercicios -> ExercisesScreen(
                        onNavigateToCalendar = { selectedIndex = MainTab.Calendario.ordinal }
                    )
                    MainTab.Calendario -> CalendarScreen()
                }
            }
        }
        if (settingsVisible) {
            SettingsDialog(onDismiss = { settingsVisible = false })
        }
    }
}

// Barra inferior: una línea separadora y un TabItem por pestaña.
@Composable
private fun GymBottomBar(
    tabs: List<MainTab>,
    selected: MainTab,
    onSelect: (MainTab) -> Unit
) {
    Column {
        HorizontalDivider(color = Line, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Mat2.copy(alpha = 0.92f))
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEach { tab ->
                TabItem(tab = tab, active = tab == selected, onClick = { onSelect(tab) })
            }
        }
    }
}

// Extensión de RowScope: permite usar `weight`, que reparte el ancho de la fila.
// El `Modifier` encadena tamaño, fondo, clic y márgenes; el orden importa.
@Composable
private fun RowScope.TabItem(tab: MainTab, active: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) Mat3 else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = if (active) Blue else ChalkDim,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = stringResource(tab.labelRes),
            color = if (active) Chalk else ChalkDim,
            fontFamily = Inter,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.02.em
        )
    }
}
