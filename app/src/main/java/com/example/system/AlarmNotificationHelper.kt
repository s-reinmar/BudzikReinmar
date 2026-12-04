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

        val timerProgressChannel = NotificationChannel(
            CHANNEL_TIMER_PROGRESS_ID,
            context.getString(R.string.notif_channel_timer_progress_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_timer_progress_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        val timerDoneChannel = NotificationChannel(
            CHANNEL_TIMER_DONE_ID,
            context.getString(R.string.notif_channel_timer_done_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_timer_done_desc)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
        }

        notificationManager.createNotificationChannel(alarmChannel)
        notificationManager.createNotificationChannel(smartChannel)
        notificationManager.createNotificationChannel(timerProgressChannel)
        notificationManager.createNotificationChannel(timerDoneChannel)
    }

    fun buildAlarmNotification(
        alarmId: Long,
        timeFormatted: String,
        label: String,
        isSmartTrigger: Boolean,
        snoozeMinutes: Int = 10,
        canSnooze: Boolean = true,
        requiresMission: Boolean = false
    ): Notification {
        ensureChannels()

        val fullScreenIntent = Intent(context, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmIntentContract.EXTRA_ALARM_TIME, timeFormatted)
            putExtra(AlarmIntentContract.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            9001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmIntentContract.ACTION_SNOOZE_ALARM
            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            9002,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmIntentContract.ACTION_DISMISS_ALARM
            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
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

        val builder = NotificationCompat.Builder(context, CHANNEL_ALARM_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notif_alarm_title, timeFormatted))
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)

        if (canSnooze) {
            builder.addAction(0, context.getString(R.string.notif_action_snooze), snoozePendingIntent)
        }
        if (!requiresMission) {
            builder.addAction(0, context.getString(R.string.notif_action_dismiss), dismissPendingIntent)
        }
        return builder.build()
    }

    fun buildSmartMonitorNotification(
        alarmTime: String,
        windowMinutes: Int
    ): Notification {
        ensureChannels()

        val openAppIntent = createOpenAppPendingIntent(9101)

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

    fun buildTimerProgressNotification(
        formattedRemaining: String,
        isPaused: Boolean,
        totalSeconds: Int,
        remainingSeconds: Int
    ): Notification {
        ensureChannels()

        val openAppIntent = createOpenAppPendingIntent(9201)
        val toggleAction = if (isPaused) {
            AlarmIntentContract.ACTION_TIMER_RESUME
        } else {
            AlarmIntentContract.ACTION_TIMER_PAUSE
        }
        val toggleLabel = context.getString(
            if (isPaused) R.string.timer_resume else R.string.timer_pause
        )
        val togglePending = createTimerServiceAction(9202, toggleAction)
        val addMinutePending = createTimerServiceAction(9203, AlarmIntentContract.ACTION_TIMER_ADD_MINUTE)
        val stopPending = createTimerServiceAction(9204, AlarmIntentContract.ACTION_TIMER_STOP)

        val title = if (isPaused) {
            context.getString(R.string.notif_timer_paused_title, formattedRemaining)
        } else {
            context.getString(R.string.notif_timer_running_title, formattedRemaining)
        }
        val body = if (isPaused) {
            context.getString(R.string.notif_timer_paused_body)
        } else {
            context.getString(R.string.notif_timer_running_body)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_TIMER_PROGRESS_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent)
            .addAction(0, toggleLabel, togglePending)

        if (!isPaused) {
            builder.addAction(0, context.getString(R.string.timer_add_one_min), addMinutePending)
        }
        builder.addAction(0, context.getString(R.string.notif_action_dismiss), stopPending)

        if (totalSeconds > 0) {
            val elapsed = (totalSeconds - remainingSeconds).coerceIn(0, totalSeconds)
            builder.setProgress(totalSeconds, elapsed, false)
        }

        return builder.build()
    }

    fun buildTimerFinishedNotification(): Notification {
        ensureChannels()

        val openAppIntent = createOpenAppPendingIntent(9210)
        val stopPending = createTimerServiceAction(9211, AlarmIntentContract.ACTION_TIMER_STOP)
        val restartPending = createTimerServiceAction(9212, AlarmIntentContract.ACTION_TIMER_RESTART)

        return NotificationCompat.Builder(context, CHANNEL_TIMER_DONE_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notif_timer_finished_title))
            .setContentText(context.getString(R.string.notif_timer_finished_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openAppIntent)
            .addAction(0, context.getString(R.string.timer_stop), stopPending)
            .addAction(0, context.getString(R.string.timer_restart), restartPending)
            .build()
    }

    fun updateTimerNotification(notification: Notification) {
        notificationManager.notify(NOTIFICATION_ID_TIMER, notification)
    }

    fun cancelTimerNotification() {
        notificationManager.cancel(NOTIFICATION_ID_TIMER)
    }

    private fun createOpenAppPendingIntent(requestCode: Int): PendingIntent {
        return PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createTimerServiceAction(requestCode: Int, action: String): PendingIntent {
        return PendingIntent.getService(
            context,
            requestCode,
            Intent(context, TimerForegroundService::class.java).apply {
                this.action = action
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ALARM_ID = "budzik_alarm_ring_channel"
        const val CHANNEL_SMART_ID = "budzik_smart_monitor_channel"
        const val CHANNEL_TIMER_PROGRESS_ID = "budzik_timer_progress_channel"
        const val CHANNEL_TIMER_DONE_ID = "budzik_timer_done_channel"
        const val NOTIFICATION_ID_ALARM = 4001
        const val NOTIFICATION_ID_SMART = 4002
        const val NOTIFICATION_ID_TIMER = 4003
    }
}
