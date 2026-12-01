package com.example

import com.example.domain.model.Alarm
import com.example.domain.model.SleepPhase
import com.example.domain.model.SmartSensitivity
import com.example.domain.model.SmartWakeConfig
import com.example.domain.model.Weekday
import com.example.domain.scheduler.AlarmTimeCalculator
import com.example.domain.scheduler.SmartWakeMotionAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AlarmSchedulingAndSmartWakeTest {

    @Test
    fun oneTimeAlarmInPastRollsOverToNextDay() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDays = emptySet(),
            nowMillis = now.timeInMillis
        )
        val result = Calendar.getInstance().apply { timeInMillis = triggerMillis }
        assertEquals(2, result.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, result.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, result.get(Calendar.MINUTE))
    }

    @Test
    fun recurringAlarmSelectsNextMatchingWeekday() {
        // 2026-12-01 is Tuesday
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(
            hour = 6,
            minute = 30,
            repeatDays = setOf(Weekday.THURSDAY, Weekday.SATURDAY),
            nowMillis = now.timeInMillis
        )
        val result = Calendar.getInstance().apply { timeInMillis = triggerMillis }
        assertEquals(Calendar.THURSDAY, result.get(Calendar.DAY_OF_WEEK))
        assertEquals(3, result.get(Calendar.DAY_OF_MONTH))
        assertEquals(6, result.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, result.get(Calendar.MINUTE))
    }

    @Test
    fun smartWindowFormatsProperlyAcrossHourBoundary() {
        val alarm = Alarm(
            id = 1L,
            hour = 7,
            minute = 15,
            smartWake = SmartWakeConfig(enabled = true, windowMinutes = 30)
        )
        assertEquals("06:45–07:15", AlarmTimeCalculator.formatSmartWindowRange(alarm))

        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 5, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = AlarmTimeCalculator.calculateNextSchedule(alarm, now.timeInMillis)
        assertNotNull(schedule.smartWindowStartMillis)
        assertEquals(
            30 * 60_000L,
            schedule.targetTriggerMillis - (schedule.smartWindowStartMillis ?: 0L)
        )
    }

    @Test
    fun motionAnalyzerDetectsDeepSleepThenTriggersOnSustainedMovement() {
        val analyzer = SmartWakeMotionAnalyzer(SmartSensitivity.MEDIUM)

        // Still phone resting on mattress (~9.81 m/s^2 gravity on Z axis)
        repeat(6) { idx ->
            val eval = analyzer.processReading(0f, 0f, 9.81f, idx * 500L)
            assertEquals(SleepPhase.DEEP_SLEEP, eval.sample.phase)
            assertFalse(eval.shouldTriggerSmartWake)
        }

        // Sustained light-sleep tossing & turning movement
        var triggered = false
        repeat(8) { idx ->
            val sign = if (idx % 2 == 0) 1f else -1f
            val eval = analyzer.processReading(sign * 1.4f, sign * 0.9f, 9.81f + sign * 1.2f, 5_000L + idx * 500L)
            if (eval.shouldTriggerSmartWake) {
                triggered = true
            }
        }
        assertTrue(triggered)
    }
}
