package com.example

import com.example.domain.timer.TimerDigitsParser
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerDigitsParserTest {

    @Test
    fun keypadEntryShiftsDigitsRightToLeftAndHandlesDoubleZeroAndDelete() {
        var digits = ""
        digits = TimerDigitsParser.appendDigit(digits, '0')
        assertEquals("", digits)

        digits = TimerDigitsParser.appendDigit(digits, '5')
        digits = TimerDigitsParser.appendDoubleZero(digits)
        assertEquals("500", digits)

        val parts = TimerDigitsParser.parseInputParts(digits)
        assertEquals(0, parts.hours)
        assertEquals(5, parts.minutes)
        assertEquals(0, parts.seconds)
        assertEquals(300L, parts.totalSeconds)

        digits = TimerDigitsParser.deleteLast(digits)
        assertEquals("50", digits)
        assertEquals(50L, TimerDigitsParser.parseInputParts(digits).totalSeconds)
    }

    @Test
    fun presetMinutesProduceExpectedDigitsAndParts() {
        val fifteenMin = TimerDigitsParser.fromMinutes(15)
        val parts = TimerDigitsParser.parseInputParts(fifteenMin)
        assertEquals(0, parts.hours)
        assertEquals(15, parts.minutes)
        assertEquals(0, parts.seconds)
        assertEquals(900L, parts.totalSeconds)
    }
}
