package com.migimnasio.ui.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class CalendarCellsTest {
    @Test
    fun monthGridStartsOnMondayAndContainsEveryDateOnce() {
        val cells = calendarCells(YearMonth.of(2026, 11))

        assertEquals(42, cells.size)
        repeat(6) { assertNull(cells[it]) }
        assertEquals(1, cells[6]?.dayOfMonth)
        assertEquals(30, cells[35]?.dayOfMonth)
    }

    @Test
    fun monthWithMondayStartHasNoLeadingEmptyCells() {
        val cells = calendarCells(YearMonth.of(2026, 6))

        assertEquals(1, cells.first()?.dayOfMonth)
    }
}
