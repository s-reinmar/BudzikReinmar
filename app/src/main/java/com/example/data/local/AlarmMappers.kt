package com.example.data.local

import com.example.domain.mission.MathDifficulty
import com.example.domain.mission.ShakeMissionDetector
import com.example.domain.mission.WakeMissionType
import com.example.domain.model.Alarm
import com.example.domain.model.SmartSensitivity
import com.example.domain.model.SmartWakeConfig
import com.example.domain.model.WakeHistoryRecord
import com.example.domain.model.WakeTriggerReason
import com.example.domain.model.Weekday

fun AlarmEntity.toDomain(): Alarm = Alarm(
    id = id,
    hour = hour,
    minute = minute,
    label = label,
    isEnabled = isEnabled,
    repeatDays = Weekday.fromBitMask(repeatDaysMask),
    smartWake = SmartWakeConfig(
        enabled = smartWakeEnabled,
        windowMinutes = smartWindowMinutes,
        sensitivity = SmartSensitivity.fromName(smartSensitivity),
        fadeInSeconds = fadeInSeconds
    ),
    vibrate = vibrate,
    snoozeMinutes = snoozeMinutes,
    ringtoneUri = ringtoneUri,
    ringtoneTitle = ringtoneTitle,
    wakeMissionType = WakeMissionType.fromName(wakeMissionType),
    mathDifficulty = MathDifficulty.fromName(mathDifficulty),
    shakeTargetCount = shakeTargetCount.coerceAtLeast(1)
        .takeIf { it > 0 } ?: ShakeMissionDetector.DEFAULT_SHAKE_TARGET_COUNT,
    createdAtMillis = createdAtMillis
)

fun Alarm.toEntity(): AlarmEntity = AlarmEntity(
    id = id,
    hour = hour,
    minute = minute,
    label = label,
    isEnabled = isEnabled,
    repeatDaysMask = Weekday.toBitMask(repeatDays),
    smartWakeEnabled = smartWake.enabled,
    smartWindowMinutes = smartWake.windowMinutes,
    smartSensitivity = smartWake.sensitivity.name,
    fadeInSeconds = smartWake.fadeInSeconds,
    vibrate = vibrate,
    snoozeMinutes = snoozeMinutes,
    ringtoneUri = ringtoneUri,
    ringtoneTitle = ringtoneTitle,
    wakeMissionType = wakeMissionType.name,
    mathDifficulty = mathDifficulty.name,
    shakeTargetCount = shakeTargetCount,
    createdAtMillis = createdAtMillis
)

fun WakeHistoryEntity.toDomain(): WakeHistoryRecord = WakeHistoryRecord(
    id = id,
    alarmId = alarmId,
    alarmLabel = alarmLabel,
    scheduledTimeMillis = scheduledTimeMillis,
    actualWakeTimeMillis = actualWakeTimeMillis,
    minutesEarly = minutesEarly,
    triggerReason = WakeTriggerReason.fromName(triggerReason),
    peakMotionScore = peakMotionScore
)

fun WakeHistoryRecord.toEntity(): WakeHistoryEntity = WakeHistoryEntity(
    id = id,
    alarmId = alarmId,
    alarmLabel = alarmLabel,
    scheduledTimeMillis = scheduledTimeMillis,
    actualWakeTimeMillis = actualWakeTimeMillis,
    minutesEarly = minutesEarly,
    triggerReason = triggerReason.name,
    peakMotionScore = peakMotionScore
)
