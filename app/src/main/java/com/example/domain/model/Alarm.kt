package com.example.domain.model

import com.example.domain.mission.MathDifficulty
import com.example.domain.mission.ShakeMissionDetector
import com.example.domain.mission.WakeMissionType
import java.util.Calendar

enum class Weekday(val calendarDay: Int, val bitMask: Int) {
    MONDAY(Calendar.MONDAY, 1 shl 0),
    TUESDAY(Calendar.TUESDAY, 1 shl 1),
    WEDNESDAY(Calendar.WEDNESDAY, 1 shl 2),
    THURSDAY(Calendar.THURSDAY, 1 shl 3),
    FRIDAY(Calendar.FRIDAY, 1 shl 4),
    SATURDAY(Calendar.SATURDAY, 1 shl 5),
    SUNDAY(Calendar.SUNDAY, 1 shl 6);

    companion object {
        val ALL: Set<Weekday> = entries.toSet()
        val WORKDAYS: Set<Weekday> = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
        val WEEKENDS: Set<Weekday> = setOf(SATURDAY, SUNDAY)

        fun fromBitMask(mask: Int): Set<Weekday> =
            entries.filter { (mask and it.bitMask) != 0 }.toSet()

        fun toBitMask(days: Set<Weekday>): Int =
            days.fold(0) { acc, day -> acc or day.bitMask }

        fun fromCalendarDay(calendarDay: Int): Weekday =
            entries.first { it.calendarDay == calendarDay }
    }
}

enum class SmartSensitivity(val movementThreshold: Float, val sustainedSamplesRequired: Int) {
    LOW(movementThreshold = 0.55f, sustainedSamplesRequired = 5),
    MEDIUM(movementThreshold = 0.32f, sustainedSamplesRequired = 4),
    HIGH(movementThreshold = 0.18f, sustainedSamplesRequired = 3);

    companion object {
        fun fromName(name: String): SmartSensitivity =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

data class SmartWakeConfig(
    val enabled: Boolean = true,
    val windowMinutes: Int = 30,
    val sensitivity: SmartSensitivity = SmartSensitivity.MEDIUM,
    val fadeInSeconds: Int = 60
)

data class Alarm(
    val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val isEnabled: Boolean = true,
    val repeatDays: Set<Weekday> = emptySet(),
    val smartWake: SmartWakeConfig = SmartWakeConfig(),
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 10,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String = "",
    val wakeMissionType: WakeMissionType = WakeMissionType.NONE,
    val mathDifficulty: MathDifficulty = MathDifficulty.MEDIUM,
    val shakeTargetCount: Int = ShakeMissionDetector.DEFAULT_SHAKE_TARGET_COUNT,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val isRecurring: Boolean
        get() = repeatDays.isNotEmpty()

    fun formattedTime(): String = "%02d:%02d".format(hour, minute)
}

enum class WakeTriggerReason {
    SMART_LIGHT_SLEEP,
    SCHEDULED_EXACT,
    PREVIEW_TEST;

    companion object {
        fun fromName(name: String): WakeTriggerReason =
            entries.firstOrNull { it.name == name } ?: SCHEDULED_EXACT
    }
}

data class WakeHistoryRecord(
    val id: Long = 0L,
    val alarmId: Long,
    val alarmLabel: String,
    val scheduledTimeMillis: Long,
    val actualWakeTimeMillis: Long,
    val minutesEarly: Int,
    val triggerReason: WakeTriggerReason,
    val peakMotionScore: Float
)
