package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * Receives AlarmManager intents for main alarm triggers, smart wake-up window activation,
 * and background countdown timer expiration.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AlarmIntentContract.ACTION_TIMER_EXPIRED) {
            val timerIntent = Intent(context, TimerForegroundService::class.java).apply {
                action = AlarmIntentContract.ACTION_TIMER_EXPIRED
            }
            ContextCompat.startForegroundService(context, timerIntent)
            return
        }

        val alarmId = intent.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return

        val scheduledMillis = intent.getLongExtra(
            AlarmIntentContract.EXTRA_SCHEDULED_MILLIS,
            System.currentTimeMillis()
        )

        when (intent.action) {
            AlarmIntentContract.ACTION_SMART_WINDOW_START -> {
                val monitorIntent = Intent(context, SmartWakeMonitorService::class.java).apply {
                    action = AlarmIntentContract.ACTION_START_SMART_MONITOR
                    putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmIntentContract.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
                }
                ContextCompat.startForegroundService(context, monitorIntent)
            }

            AlarmIntentContract.ACTION_ALARM_TRIGGER -> {
                val ringIntent = Intent(context, AlarmRingingService::class.java).apply {
                    action = AlarmIntentContract.ACTION_ALARM_TRIGGER
                    putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmIntentContract.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
                    putExtra(
                        AlarmIntentContract.EXTRA_TRIGGER_REASON,
                        intent.getStringExtra(AlarmIntentContract.EXTRA_TRIGGER_REASON)
                    )
                }
                ContextCompat.startForegroundService(context, ringIntent)
            }
        }
    }
}
