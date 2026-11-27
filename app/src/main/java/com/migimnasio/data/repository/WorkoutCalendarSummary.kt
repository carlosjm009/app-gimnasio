package com.migimnasio.data.repository

import com.migimnasio.data.local.ColorSetsForDate
import java.time.YearMonth

data class DailyWorkoutSummary(
    val dateKey: String,
    val colors: List<String>,
    val totalSets: Int
)

data class WorkoutCalendarSummary(
    val month: YearMonth,
    val days: List<DailyWorkoutSummary>,
    val trainedDays: Int,
    val totalSets: Int
)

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
