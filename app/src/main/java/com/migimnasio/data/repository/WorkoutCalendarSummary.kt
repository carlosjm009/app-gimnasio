package com.migimnasio.data.repository

import com.migimnasio.data.local.ColorSetsForDate
import java.time.YearMonth

/** Resumen de un día: colores entrenados y series totales. */
data class DailyWorkoutSummary(
    val dateKey: String,
    val colors: List<String>,
    val totalSets: Int
)

/** Resumen de un mes completo, listo para pintar el calendario. */
data class WorkoutCalendarSummary(
    val month: YearMonth,
    val days: List<DailyWorkoutSummary>,
    val trainedDays: Int,
    val totalSets: Int
)

/**
 * Convierte las filas (día, color, series) en un resumen por día.
 *
 * Kotlin: `groupBy` agrupa en un mapa, `toSortedMap` lo ordena por clave y `map` transforma
 * cada elemento. `Clase::propiedad` es una referencia, equivale a `{ it.propiedad }`.
 */
fun buildMonthlySummary(
    month: YearMonth,
    aggregates: List<ColorSetsForDate>
): WorkoutCalendarSummary {
    val days = aggregates
        .groupBy(ColorSetsForDate::dateKey)
        .toSortedMap()
        .map { (dateKey, records) ->
            DailyWorkoutSummary(
                dateKey = dateKey,
                colors = records.map(ColorSetsForDate::colorKey).distinct(),
                totalSets = records.sumOf(ColorSetsForDate::totalSets)
            )
        }
    return WorkoutCalendarSummary(
        month = month,
        days = days,
        trainedDays = days.size,
        totalSets = days.sumOf(DailyWorkoutSummary::totalSets)
    )
}
