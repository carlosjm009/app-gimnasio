package com.migimnasio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogInputTest {
    @Test
    fun acceptsCommaAndDotAsDecimalSeparator() {
        assertEquals(LogInputResult.Valid(3, 8, 62.5), parseLogInput("3", "8", "62,5"))
        assertEquals(LogInputResult.Valid(3, 8, 62.5), parseLogInput("3", "8", "62.5"))
    }

    @Test
    fun emptyWeightIsAllowedAndMeansNoWeight() {
        assertEquals(LogInputResult.Valid(1, 10, null), parseLogInput("1", "10", ""))
        assertEquals(LogInputResult.Valid(1, 10, null), parseLogInput(" 1 ", " 10 ", "  "))
    }

    @Test
    fun rejectsOutOfRangeAndMalformedValues() {
        assertTrue(parseLogInput("0", "10", "") is LogInputResult.Invalid)
        assertTrue(parseLogInput("21", "10", "") is LogInputResult.Invalid)
        assertTrue(parseLogInput("3", "0", "") is LogInputResult.Invalid)
        assertTrue(parseLogInput("3", "201", "") is LogInputResult.Invalid)
        assertTrue(parseLogInput("3", "10", "501") is LogInputResult.Invalid)
        assertTrue(parseLogInput("3", "10", "6,2,1") is LogInputResult.Invalid)
        assertTrue(parseLogInput("", "10", "") is LogInputResult.Invalid)
    }
}
