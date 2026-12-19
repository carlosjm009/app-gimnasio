package com.migimnasio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.migimnasio.R
import com.migimnasio.ui.theme.Chalk
import com.migimnasio.ui.theme.ChalkDim
import com.migimnasio.ui.theme.Inter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Idioma usado para escribir las fechas.
private val SpanishLocale: Locale = Locale.forLanguageTag("es-ES")

/** Fecha corta en español con cada palabra capitalizada, p. ej. "Vie, 27 Nov". */
fun todayLabel(today: LocalDate = LocalDate.now()): String {
    val formatter = DateTimeFormatter.ofPattern("EEE, d MMM", SpanishLocale)
    return today.format(formatter)
        .replace(".", "")
        .split(" ")
        .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase(SpanishLocale) } }
}

// Compose: `Row` coloca en horizontal y `Column` en vertical. `dp` mide espacios y `sp` texto.
@Composable
fun GymTopBar(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateText = remember { todayLabel() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "MI GIMNASIO",
                color = Chalk,
                fontFamily = Inter,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.14.em
            )
            Text(
                text = "RELOJ & REGISTRO",
                color = ChalkDim,
                fontFamily = Inter,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.12.em,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = dateText,
                color = ChalkDim,
                fontFamily = Inter,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.ajustes_desc),
                    tint = ChalkDim
                )
            }
        }
    }
}
