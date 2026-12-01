package com.example.domain.scheduler

import com.example.domain.model.Alarm
import com.example.domain.model.Weekday
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class AlarmScheduleWindow(
    val targetTriggerMillis: Long,
    val smartWindowStartMillis: Long?
)

/**
 * Pure deterministic time calculations for one-time, recurring, and smart-window alarms.
 */
object AlarmTimeCalculator {

    fun calculateNextSchedule(
        alarm: Alarm,
        nowMillis: Long = System.currentTimeMillis()
    ): AlarmScheduleWindow {
        val targetMillis = calculateNextTriggerMillis(
            hour = alarm.hour,
            minute = alarm.minute,
            repeatDays = alarm.repeatDays,
            nowMillis = nowMillis
        )
        val smartStart = if (alarm.smartWake.enabled && alarm.smartWake.windowMinutes > 0) {
            val candidate = targetMillis - TimeUnit.MINUTES.toMillis(alarm.smartWake.windowMinutes.toLong())
            maxOf(candidate, nowMillis + 1_000L)
        } else {
            null
        }
        return AlarmScheduleWindow(
            targetTriggerMillis = targetMillis,
            smartWindowStartMillis = smartStart
        )
    }

    fun calculateNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDays: Set<Weekday>,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (repeatDays.isEmpty()) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (dayOffset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val weekday = Weekday.fromCalendarDay(check.get(Calendar.DAY_OF_WEEK))
            if (weekday in repeatDays && check.timeInMillis > nowMillis) {
                return check.timeInMillis
            }
        }

        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun formatSmartWindowRange(alarm: Alarm): String {
        val totalMinutes = alarm.hour * 60 + alarm.minute
        val startTotal = (totalMinutes - alarm.smartWake.windowMinutes + 24 * 60) % (24 * 60)
        val startHour = startTotal / 60
        val startMinute = startTotal % 60
        return "%02d:%02d–%02d:%02d".format(startHour, startMinute, alarm.hour, alarm.minute)
    }

    fun formatTimeRemainingPolish(
        targetMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val diffMillis = (targetMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis) +
            if (diffMillis % 60_000L > 0L) 1L else 0L

        if (totalMinutes < 1L) {
            return "Za mniej niż minutę"
        }

        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60

        return buildString {
            append("Za ")
            if (days > 0) {
                append(days)
                append(if (days == 1L) " dzień" else " dni")
                if (hours > 0) {
                    append(" ")
                    append(hours)
                    append(" godz.")
                }
            } else if (hours > 0) {
                append(hours)
                append(" godz.")
                if (minutes > 0) {
                    append(" ")
                    append(minutes)
                    append(" min")
                }
            } else {
                append(minutes)
                append(" min")
            }
        }
    }
}
