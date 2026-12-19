package com.migimnasio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Material 3 asigna colores por función (primary, surface, error...). Los "on..." son los del
// contenido que va encima de cada uno.
private val DarkColorScheme = darkColorScheme(
    background = Mat,
    surface = Mat2,
    surfaceVariant = Mat3,
    onBackground = Chalk,
    onSurface = Chalk,
    onSurfaceVariant = ChalkDim,
    primary = Blue,
    secondary = Green,
    tertiary = Yellow,
    error = Red,
    outline = Line,
    onPrimary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFF08150C),
    onTertiary = Color(0xFF000000),
    onError = Color(0xFFFFFFFF)
)

/** Tema oscuro fijo de Mi Gimnasio (réplica del diseño de index.html). */
@Composable
fun MiGimnasioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
