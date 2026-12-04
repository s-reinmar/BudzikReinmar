package com.example

import com.example.ui.nightclock.NightClockShiftPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NightClockTest {

    @Test
    fun shiftPattern_movesAcrossStepsAndWrapsSafely() {
        val initial = NightClockShiftPattern.offsetForStep(0)
        val next = NightClockShiftPattern.offsetForStep(1)
        val later = NightClockShiftPattern.offsetForStep(4)
        val wrapped = NightClockShiftPattern.offsetForStep(8)

        assertEquals(0 to 0, initial)
        assertNotEquals(initial, next)
        assertNotEquals(next, later)
        assertEquals(initial, wrapped)
        assertEquals(2 * 60 * 1000L, NightClockShiftPattern.SHIFT_INTERVAL_MS)
    }

    @Test
    fun clampBrightness_keepsWithinPerViewRange() {
        assertEquals(0.03f, NightClockShiftPattern.clampBrightness(-0.5f), 0.0001f)
        assertEquals(0.55f, NightClockShiftPattern.clampBrightness(0.55f), 0.0001f)
        assertEquals(1.0f, NightClockShiftPattern.clampBrightness(1.4f), 0.0001f)
    }
}
