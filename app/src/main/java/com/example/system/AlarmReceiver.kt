package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * Receives AlarmManager intents for main alarm triggers, smart wake-up window activation,
 * notification Snooze/Dismiss actions, and background countdown timer expiration.
 * Acquires a handoff CPU WakeLock before starting foreground services so the CPU cannot
 * return to Deep Doze between onReceive() and Service.onStartCommand().
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AlarmIntentContract.ACTION_TIMER_EXPIRED -> {
                val timerIntent = Intent(context, TimerForegroundService::class.java).apply {
                    action = AlarmIntentContract.ACTION_TIMER_EXPIRED
                }
                ContextCompat.startForegroundService(context, timerIntent)
                return
            }

            AlarmIntentContract.ACTION_SNOOZE_ALARM,
            AlarmIntentContract.ACTION_DISMISS_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L)
                val controlIntent = Intent(context, AlarmRingingService::class.java).apply {
                    action = intent.action
                    if (alarmId > 0L) {
                        putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
                    }
                }
                // Safe against BackgroundServiceStartNotAllowedException on API 31+
                val started = runCatching { context.startService(controlIntent) }.isSuccess
                if (!started) {
                    runCatching { context.stopService(Intent(context, AlarmRingingService::class.java)) }
                }
                return
            }
        }

        val alarmId = intent.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return

        val scheduledMillis = intent.getLongExtra(
            AlarmIntentContract.EXTRA_SCHEDULED_MILLIS,
            System.currentTimeMillis()
        )

        when (intent.action) {
            AlarmIntentContract.ACTION_SMART_WINDOW_START -> {
                AlarmWakeLock.acquireCpuWakeLock(context)
                val monitorIntent = Intent(context, SmartWakeMonitorService::class.java).apply {
                    action = AlarmIntentContract.ACTION_START_SMART_MONITOR
                    putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmIntentContract.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
                }
                ContextCompat.startForegroundService(context, monitorIntent)
            }

            AlarmIntentContract.ACTION_ALARM_TRIGGER -> {
                // Hold CPU awake across BroadcastReceiver -> ForegroundService handoff
                AlarmWakeLock.acquireCpuWakeLock(context)
                val ringIntent = Intent(context, AlarmRingingService::class.java).apply {
                    action = AlarmIntentContract.ACTION_ALARM_TRIGGER
                    putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmIntentContract.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
                    putExtra(
                        AlarmIntentContract.EXTRA_TRIGGER_REASON,
                        intent.getStringExtra(AlarmIntentContract.EXTRA_TRIGGER_REASON)
                    )
                    if (intent.hasExtra(AlarmIntentContract.EXTRA_ALARM_HOUR)) {
                        putExtra(
                            AlarmIntentContract.EXTRA_ALARM_HOUR,
                            intent.getIntExtra(AlarmIntentContract.EXTRA_ALARM_HOUR, -1)
                        )
                    }
                    if (intent.hasExtra(AlarmIntentContract.EXTRA_ALARM_MINUTE)) {
                        putExtra(
                            AlarmIntentContract.EXTRA_ALARM_MINUTE,
                            intent.getIntExtra(AlarmIntentContract.EXTRA_ALARM_MINUTE, -1)
                        )
                    }
                    intent.getStringExtra(AlarmIntentContract.EXTRA_ALARM_LABEL)?.let { label ->
                        putExtra(AlarmIntentContract.EXTRA_ALARM_LABEL, label)
                    }
                    if (intent.hasExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES)) {
                        putExtra(
                            AlarmIntentContract.EXTRA_SNOOZE_MINUTES,
                            intent.getIntExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, 10)
                        )
                    }
                    if (intent.hasExtra(AlarmIntentContract.EXTRA_IS_SNOOZE)) {
                        putExtra(
                            AlarmIntentContract.EXTRA_IS_SNOOZE,
                            intent.getBooleanExtra(AlarmIntentContract.EXTRA_IS_SNOOZE, false)
                        )
                    }
                    if (intent.hasExtra(AlarmIntentContract.EXTRA_SNOOZE_COUNT)) {
                        putExtra(
                            AlarmIntentContract.EXTRA_SNOOZE_COUNT,
                            intent.getIntExtra(AlarmIntentContract.EXTRA_SNOOZE_COUNT, 0)
                        )
                    }
                }
                ContextCompat.startForegroundService(context, ringIntent)
            }
        }
    }
}
