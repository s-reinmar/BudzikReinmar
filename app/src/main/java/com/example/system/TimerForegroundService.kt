package com.example.system

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.example.BudzikApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service keeping the countdown timer running reliably in the background
 * with live remaining-time progress notifications and direct stop/pause/resume actions.
 */
class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var lastRenderedSecond: Long = -1L
    private var lastRenderedPhase: TimerPhase? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val container = (application as BudzikApplication).container
        val controller = container.timerController

        when (intent?.action) {
            AlarmIntentContract.ACTION_TIMER_PAUSE -> controller.pauseTimer()
            AlarmIntentContract.ACTION_TIMER_RESUME -> controller.resumeTimer()
            AlarmIntentContract.ACTION_TIMER_ADD_MINUTE -> controller.addOneMinute()
            AlarmIntentContract.ACTION_TIMER_RESTART -> controller.restartLastTimer()
            AlarmIntentContract.ACTION_TIMER_EXPIRED -> controller.onScheduledExpirationReached()
            AlarmIntentContract.ACTION_TIMER_STOP -> {
                controller.resetToIdle()
                stopServiceCleanly(container.notificationHelper)
                return START_NOT_STICKY
            }
        }

        val currentState = controller.state.value
        if (currentState.phase == TimerPhase.IDLE) {
            stopServiceCleanly(container.notificationHelper)
            return START_NOT_STICKY
        }

        promoteToForeground(currentState, container.notificationHelper)
        startObservingTimerState(controller, container.notificationHelper)
        return START_STICKY
    }

    private fun startObservingTimerState(
        controller: TimerController,
        notificationHelper: AlarmNotificationHelper
    ) {
        if (observerJob?.isActive == true) return
        observerJob = serviceScope.launch {
            controller.state.collectLatest { state ->
                if (state.phase == TimerPhase.IDLE) {
                    stopServiceCleanly(notificationHelper)
                    return@collectLatest
                }

                val displaySecond = (state.remainingMillis + 999L) / 1000L
                val phaseChanged = state.phase != lastRenderedPhase
                val secondChanged = displaySecond != lastRenderedSecond

                if (phaseChanged || secondChanged) {
                    lastRenderedPhase = state.phase
                    lastRenderedSecond = displaySecond
                    if (phaseChanged) {
                        promoteToForeground(state, notificationHelper)
                    } else {
                        notificationHelper.updateTimerNotification(buildNotification(state, notificationHelper))
                    }
                }
            }
        }
    }

    private fun promoteToForeground(
        state: TimerState,
        notificationHelper: AlarmNotificationHelper
    ) {
        val notification = buildNotification(state, notificationHelper)
        val fgsType = when {
            state.phase == TimerPhase.FINISHED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            else -> 0
        }

        if (fgsType != 0) {
            ServiceCompat.startForeground(
                this,
                AlarmNotificationHelper.NOTIFICATION_ID_TIMER,
                notification,
                fgsType
            )
        } else {
            startForeground(AlarmNotificationHelper.NOTIFICATION_ID_TIMER, notification)
        }
    }

    private fun buildNotification(
        state: TimerState,
        notificationHelper: AlarmNotificationHelper
    ): android.app.Notification {
        return if (state.phase == TimerPhase.FINISHED) {
            notificationHelper.buildTimerFinishedNotification()
        } else {
            val parts = state.displayParts
            val formatted = "%02d:%02d:%02d".format(parts.hours, parts.minutes, parts.seconds)
            val totalSecs = (state.totalDurationMillis / 1000L).toInt().coerceAtLeast(1)
            val remainingSecs = ((state.remainingMillis + 999L) / 1000L).toInt().coerceIn(0, totalSecs)
            notificationHelper.buildTimerProgressNotification(
                formattedRemaining = formatted,
                isPaused = state.phase == TimerPhase.PAUSED,
                totalSeconds = totalSecs,
                remainingSeconds = remainingSecs
            )
        }
    }

    private fun stopServiceCleanly(notificationHelper: AlarmNotificationHelper) {
        observerJob?.cancel()
        observerJob = null
        lastRenderedSecond = -1L
        lastRenderedPhase = null
        notificationHelper.cancelTimerNotification()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
