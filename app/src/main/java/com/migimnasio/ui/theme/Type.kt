package com.migimnasio.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.migimnasio.R

// Compose: una FontFamily agrupa los archivos de res/font; `R.font.nombre` es su referencia.
val BebasNeue = FontFamily(
    Font(R.font.bebas_neue_regular, FontWeight.Normal)
)

// Un archivo por grosor; Compose elige según el FontWeight pedido.
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

// Un TextStyle agrupa estilo de texto reutilizable.
val SectionTitle = TextStyle(
    fontFamily = BebasNeue,
    fontSize = 15.sp,
    letterSpacing = 0.08.em,
    color = ChalkDim,
    fontWeight = FontWeight.Normal
)

val StopwatchDigits = TextStyle(
    fontFamily = BebasNeue,
    fontSize = 52.sp,
    letterSpacing = 0.02.em,
    fontFeatureSettings = "tnum",
    color = Chalk
)

// `copy` crea otro estilo cambiando solo lo indicado.
val CountdownDigits = StopwatchDigits.copy(fontSize = 56.sp)

/** Texto de números/contadores con cifras tabulares. */
val TabularNumbers = TextStyle(
    fontFamily = Inter,
    fontWeight = FontWeight.Bold,
    fontFeatureSettings = "tnum"
)

// Tipografía de Material 3: asigna un estilo a cada función (cuerpo, título, etiqueta).
val AppTypography = Typography(
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    titleMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
)
