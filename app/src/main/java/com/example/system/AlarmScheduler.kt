package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.domain.model.Alarm
import com.example.domain.model.WakeTriggerReason
import com.example.domain.scheduler.AlarmTimeCalculator
import java.util.concurrent.TimeUnit

interface AlarmScheduler {
    fun canScheduleExactAlarms(): Boolean
    fun schedule(alarm: Alarm)
    fun scheduleAfter(alarm: Alarm, afterMillis: Long) = schedule(alarm)
    fun scheduleSnooze(alarm: Alarm, snoozeMinutes: Int)
    fun scheduleSnooze(alarm: Alarm, snoozeMinutes: Int, snoozeCount: Int) =
        scheduleSnooze(alarm, snoozeMinutes)
    fun cancel(alarmId: Long)
}

class AndroidAlarmScheduler(
    private val context: Context
) : AlarmScheduler {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun schedule(alarm: Alarm) {
        scheduleInternal(alarm = alarm, nowMillis = System.currentTimeMillis())
    }

    override fun scheduleAfter(alarm: Alarm, afterMillis: Long) {
        scheduleInternal(
            alarm = alarm,
            nowMillis = maxOf(System.currentTimeMillis(), afterMillis)
        )
    }

    private fun scheduleInternal(alarm: Alarm, nowMillis: Long) {
        cancel(alarm.id)
        if (!alarm.isEnabled) return

        val scheduleWindow = AlarmTimeCalculator.calculateNextSchedule(alarm, nowMillis = nowMillis)
        val triggerIntent = buildTriggerPendingIntent(
            alarm = alarm,
            alarmId = alarm.id,
            scheduledMillis = scheduleWindow.targetTriggerMillis,
            requestCode = mainRequestCode(alarm.id),
            isSnooze = false
        )

        val showIntent = buildShowPendingIntent(alarm.id)

        if (canScheduleExactAlarms()) {
            val clockInfo = AlarmManager.AlarmClockInfo(scheduleWindow.targetTriggerMillis, showIntent)
            alarmManager.setAlarmClock(clockInfo, triggerIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                scheduleWindow.targetTriggerMillis,
                triggerIntent
            )
        }

        val smartStartMillis = scheduleWindow.smartWindowStartMillis
        if (smartStartMillis != null && smartStartMillis < scheduleWindow.targetTriggerMillis - 10_000L) {
            val smartIntent = buildSmartWindowPendingIntent(
                alarmId = alarm.id,
                scheduledMillis = scheduleWindow.targetTriggerMillis,
                requestCode = smartRequestCode(alarm.id)
            )
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    smartStartMillis,
                    smartIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    smartStartMillis,
                    smartIntent
                )
            }
        }
    }

    override fun scheduleSnooze(alarm: Alarm, snoozeMinutes: Int) {
        scheduleSnooze(alarm, snoozeMinutes, snoozeCount = 1)
    }

    override fun scheduleSnooze(alarm: Alarm, snoozeMinutes: Int, snoozeCount: Int) {
        val snoozeTriggerMillis =
            System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(snoozeMinutes.toLong())
        val pendingIntent = buildTriggerPendingIntent(
            alarm = alarm,
            alarmId = alarm.id,
            scheduledMillis = snoozeTriggerMillis,
            requestCode = snoozeRequestCode(alarm.id),
            isSnooze = true,
            snoozeCount = snoozeCount
        )
        val showIntent = buildShowPendingIntent(alarm.id)

        if (canScheduleExactAlarms()) {
            val clockInfo = AlarmManager.AlarmClockInfo(snoozeTriggerMillis, showIntent)
            alarmManager.setAlarmClock(clockInfo, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                snoozeTriggerMillis,
                pendingIntent
            )
        }
    }

    override fun cancel(alarmId: Long) {
        alarmManager.cancel(
            buildTriggerPendingIntent(
                alarm = null,
                alarmId = alarmId,
                scheduledMillis = 0L,
                requestCode = mainRequestCode(alarmId),
                isSnooze = false
            )
        )
        alarmManager.cancel(
            buildSmartWindowPendingIntent(alarmId, 0L, smartRequestCode(alarmId))
        )
        alarmManager.cancel(
            buildTriggerPendingIntent(
                alarm = null,
                alarmId = alarmId,
                scheduledMillis = 0L,
                requestCode = snoozeRequestCode(alarmId),
                isSnooze = true
            )
        )
    }

    private fun buildShowPendingIntent(alarmId: Long): PendingIntent {
        return PendingIntent.getActivity(
            context,
            showRequestCode(alarmId),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildTriggerPendingIntent(
        alarm: Alarm?,
        alarmId: Long,
        scheduledMillis: Long,
        requestCode: Int,
        isSnooze: Boolean,
        snoozeCount: Int = 0
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmIntentContract.ACTION_ALARM_TRIGGER
            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmIntentContract.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
            putExtra(AlarmIntentContract.EXTRA_TRIGGER_REASON, WakeTriggerReason.SCHEDULED_EXACT.name)
            putExtra(AlarmIntentContract.EXTRA_IS_SNOOZE, isSnooze)
            putExtra(AlarmIntentContract.EXTRA_SNOOZE_COUNT, snoozeCount)
            if (alarm != null) {
                putExtra(AlarmIntentContract.EXTRA_ALARM_HOUR, alarm.hour)
                putExtra(AlarmIntentContract.EXTRA_ALARM_MINUTE, alarm.minute)
                if (alarm.label.isNotBlank()) {
                    putExtra(AlarmIntentContract.EXTRA_ALARM_LABEL, alarm.label)
                }
                putExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildSmartWindowPendingIntent(
        alarmId: Long,
        scheduledMillis: Long,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmIntentContract.ACTION_SMART_WINDOW_START
            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmIntentContract.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun mainRequestCode(alarmId: Long): Int = (alarmId.toInt() * 10) + 1
    private fun smartRequestCode(alarmId: Long): Int = (alarmId.toInt() * 10) + 2
    private fun snoozeRequestCode(alarmId: Long): Int = (alarmId.toInt() * 10) + 3
    private fun showRequestCode(alarmId: Long): Int = (alarmId.toInt() * 10) + 4
}
