package com.example

import com.example.domain.stopwatch.StopwatchFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class StopwatchFormatterTest {

    @Test
    fun formatsZeroAndSubMinuteValuesAccurately() {
        assertEquals("00:00.00", StopwatchFormatter.formatFull(0L))
        assertEquals("00:05.42", StopwatchFormatter.formatFull(5_420L))
        assertEquals("01:09.07", StopwatchFormatter.formatFull(69_079L))
    }

    @Test
    fun clampsNegativeInputToZero() {
        assertEquals("00:00.00", StopwatchFormatter.formatFull(-250L))
    }
}
