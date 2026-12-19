package com.migimnasio.ui.components

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.migimnasio.ui.theme.Blue
import com.migimnasio.ui.theme.Mat
import com.migimnasio.ui.theme.Yellow
import kotlin.math.hypot

/**
 * Fondo principal: color mat con sutiles gradientes radiales azul (arriba-izquierda)
 * y amarillo (arriba-derecha), igual que `.app` en index.html.
 */
// Kotlin: extensión de Modifier, se usa como Modifier.appBackground().
// Compose: `drawBehind` dibuja detrás del contenido.
fun Modifier.appBackground(): Modifier = this
    .background(Mat)
    .drawBehind {
        val w = size.width
        val h = size.height

        val blueCenter = Offset(w * 0.15f, 0f)
        val blueRadius = hypot(w * 0.85f, h) * 0.45f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Blue.copy(alpha = 0.10f),
                    1f to Color.Transparent
                ),
                center = blueCenter,
                radius = blueRadius
            )
        )

        val yellowCenter = Offset(w, h * 0.10f)
        val yellowRadius = hypot(w, h * 0.90f) * 0.40f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Yellow.copy(alpha = 0.06f),
                    1f to Color.Transparent
                ),
                center = yellowCenter,
                radius = yellowRadius
            )
        )
    }
