package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.ringing.AlarmRingActivity

class AlarmNotificationHelper(
    private val context: Context
) {
    private val notificationManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM_ID,
            context.getString(R.string.notif_channel_alarm_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_alarm_desc)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
        }

        val smartChannel = NotificationChannel(
            CHANNEL_SMART_ID,
            context.getString(R.string.notif_channel_smart_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_smart_desc)
            setShowBadge(false)
        }

        notificationManager.createNotificationChannel(alarmChannel)
        notificationManager.createNotificationChannel(smartChannel)
    }

    fun buildAlarmNotification(
        alarmId: Long,
        timeFormatted: String,
        label: String,
        isSmartTrigger: Boolean
    ): Notification {
        ensureChannels()

        val fullScreenIntent = Intent(context, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            9001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmIntentContract.ACTION_SNOOZE_ALARM
            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
        }
        val snoozePendingIntent = PendingIntent.getService(
            context,
            9002,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmIntentContract.ACTION_DISMISS_ALARM
            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPendingIntent = PendingIntent.getService(
            context,
            9003,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = when {
            label.isNotBlank() -> label
            isSmartTrigger -> context.getString(R.string.ringing_smart_badge)
            else -> context.getString(R.string.ringing_scheduled_badge)
        }

        return NotificationCompat.Builder(context, CHANNEL_ALARM_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notif_alarm_title, timeFormatted))
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, context.getString(R.string.notif_action_snooze), snoozePendingIntent)
            .addAction(0, context.getString(R.string.notif_action_dismiss), dismissPendingIntent)
            .build()
    }

    fun buildSmartMonitorNotification(
        alarmTime: String,
        windowMinutes: Int
    ): Notification {
        ensureChannels()

        val openAppIntent = PendingIntent.getActivity(
            context,
            9101,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            context,
            9102,
            Intent(context, SmartWakeMonitorService::class.java).apply {
                action = AlarmIntentContract.ACTION_STOP_SMART_MONITOR
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_SMART_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notif_smart_title))
            .setContentText(context.getString(R.string.notif_smart_body, alarmTime, windowMinutes))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, context.getString(R.string.smart_stop_watch), stopIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ALARM_ID = "budzik_alarm_ring_channel"
        const val CHANNEL_SMART_ID = "budzik_smart_monitor_channel"
        const val NOTIFICATION_ID_ALARM = 4001
        const val NOTIFICATION_ID_SMART = 4002
    }
}
