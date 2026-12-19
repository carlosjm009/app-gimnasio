package com.migimnasio.data.repository

import com.migimnasio.data.local.ColorSetsForDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

class GymRepositoryTest {
    @Test
    fun nextColorBalancesCountsAndKeepsCycleOrderOnTies() {
        assertEquals("green", GymRepository.nextColor(listOf("blue", "blue", "unknown")))
        assertEquals("blue", GymRepository.nextColor(emptyList()))
    }

    @Test
    fun dateKeyUsesTheSuppliedLocalTimeZone() {
        val timestamp = Instant.parse("2026-01-01T00:30:00Z").toEpochMilli()
        assertEquals(
            "2025-12-31",
            GymRepository.dateKey(timestamp, ZoneId.of("America/Los_Angeles"))
        )
    }

    @Test
    fun monthlySummaryCombinesColorsAndTotalsByLocalDate() {
        val summary = buildMonthlySummary(
            YearMonth.of(2026, 11),
            listOf(
                ColorSetsForDate("2026-11-02", "blue", 3),
                ColorSetsForDate("2026-11-02", "red", 2),
                ColorSetsForDate("2026-11-18", "green", 4)
            )
        )

        assertEquals(2, summary.trainedDays)
        assertEquals(9, summary.totalSets)
        assertEquals(listOf("blue", "red"), summary.days.first().colors)
        assertEquals(5, summary.days.first().totalSets)
    }
}
