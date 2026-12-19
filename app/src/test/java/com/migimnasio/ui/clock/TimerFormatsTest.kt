package com.migimnasio.ui.clock

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerFormatsTest {
    @Test
    fun stopwatchFormatsTenthsAndDoesNotWrapMinutes() {
        assertEquals("00:09.9", TimerFormats.formatStopwatch(9_990L))
        assertEquals("123:04.5", TimerFormats.formatStopwatch(7_384_500L))
    }

    @Test
    fun countdownRoundsToTheDisplayedSecondAndClampsAtZero() {
        assertEquals("01:00", TimerFormats.formatCountdown(59_600L))
        assertEquals("00:00", TimerFormats.formatCountdown(-1L))
    }
}
