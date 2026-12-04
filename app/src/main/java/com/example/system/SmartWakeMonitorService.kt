package com.example.system

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.BudzikApplication
import com.example.domain.model.Alarm
import com.example.domain.model.WakeTriggerReason
import com.example.domain.scheduler.AlarmTimeCalculator
import com.example.domain.scheduler.SmartWakeMotionAnalyzer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Foreground service that reads real hardware accelerometer events during the smart wake-up
 * window and triggers the alarm early when sustained light-sleep movement is detected.
 */
class SmartWakeMonitorService : Service(), SensorEventListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var sensorManager: SensorManager

    private var analyzer: SmartWakeMotionAnalyzer = SmartWakeMotionAnalyzer()
    private var monitoredAlarm: Alarm? = null
    private var scheduledTargetMillis: Long = 0L
    private var windowStartMillis: Long = 0L
    private var lastSampleMillis: Long = 0L
    private var hasTriggeredAlarm: Boolean = false
    private var monitorWakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AlarmIntentContract.ACTION_STOP_SMART_MONITOR) {
            stopMonitoringAndSelf()
            return START_NOT_STICKY
        }

        val container = (application as BudzikApplication).container
        val alarmId = intent?.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L) ?: -1L
        val passedScheduledMillis = intent?.getLongExtra(
            AlarmIntentContract.EXTRA_SCHEDULED_MILLIS,
            0L
        ) ?: 0L

        val initialNotification = container.notificationHelper.buildSmartMonitorNotification(
            alarmTime = "--:--",
            windowMinutes = 30
        )
        startForegroundSpecialUse(initialNotification)

        serviceScope.launch {
            val alarm = if (alarmId > 0L) {
                container.alarmRepository.getById(alarmId)
            } else {
                container.alarmRepository.getEnabledAlarms()
                    .filter { it.smartWake.enabled }
                    .minByOrNull { AlarmTimeCalculator.calculateNextSchedule(it).targetTriggerMillis }
            }

            if (alarm == null) {
                stopMonitoringAndSelf()
                return@launch
            }

            val schedule = AlarmTimeCalculator.calculateNextSchedule(alarm)
            val targetMillis = if (passedScheduledMillis > System.currentTimeMillis()) {
                passedScheduledMillis
            } else {
                schedule.targetTriggerMillis
            }
            val windowMs = TimeUnit.MINUTES.toMillis(alarm.smartWake.windowMinutes.toLong())

            monitoredAlarm = alarm
            scheduledTargetMillis = targetMillis
            windowStartMillis = targetMillis - windowMs
            hasTriggeredAlarm = false
            analyzer = SmartWakeMotionAnalyzer(alarm.smartWake.sensitivity)

            val lockDurationMs = (targetMillis - System.currentTimeMillis())
                .coerceIn(TimeUnit.MINUTES.toMillis(2), TimeUnit.MINUTES.toMillis(90)) +
                TimeUnit.MINUTES.toMillis(2)
            acquireMonitorWakeLock(lockDurationMs)
            AlarmWakeLock.releaseCpuWakeLock()

            val updatedNotification = container.notificationHelper.buildSmartMonitorNotification(
                alarmTime = alarm.formattedTime(),
                windowMinutes = alarm.smartWake.windowMinutes
            )
            startForegroundSpecialUse(updatedNotification)

            val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            container.runtimeStateHolder.setSmartMonitoringStarted(
                alarmId = alarm.id,
                alarmTime = alarm.formattedTime(),
                windowMinutes = alarm.smartWake.windowMinutes,
                sensorAvailable = accelerometer != null
            )

            sensorManager.unregisterListener(this@SmartWakeMonitorService)
            if (accelerometer != null) {
                sensorManager.registerListener(
                    this@SmartWakeMonitorService,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_NORMAL
                )
            }
        }

        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (hasTriggeredAlarm) return
        val now = System.currentTimeMillis()
        if (now - lastSampleMillis < 500L) return
        lastSampleMillis = now

        val evaluation = analyzer.processReading(
            x = event.values[0],
            y = event.values[1],
            z = event.values[2],
            timestampMillis = now
        )

        val container = (application as BudzikApplication).container
        container.runtimeStateHolder.appendMotionSample(
            sample = evaluation.sample,
            peakScore = evaluation.peakScore
        )

        val alarm = monitoredAlarm ?: return
        val inSmartWindow = now in windowStartMillis..scheduledTargetMillis
        val reachedDeadline = now >= scheduledTargetMillis

        if (reachedDeadline || (inSmartWindow && evaluation.shouldTriggerSmartWake)) {
            hasTriggeredAlarm = true
            val minutesEarly = TimeUnit.MILLISECONDS.toMinutes(
                (scheduledTargetMillis - now).coerceAtLeast(0L)
            ).toInt()
            val reason = if (inSmartWindow && !reachedDeadline) {
                WakeTriggerReason.SMART_LIGHT_SLEEP
            } else {
                WakeTriggerReason.SCHEDULED_EXACT
            }

            // Cancel deadline trigger to avoid double-ringing
            container.alarmScheduler.cancel(alarm.id)

            AlarmWakeLock.acquireCpuWakeLock(this)
            val ringIntent = Intent(this, AlarmRingingService::class.java).apply {
                action = AlarmIntentContract.ACTION_ALARM_TRIGGER
                putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarm.id)
                putExtra(AlarmIntentContract.EXTRA_SCHEDULED_MILLIS, scheduledTargetMillis)
                putExtra(AlarmIntentContract.EXTRA_TRIGGER_REASON, reason.name)
                putExtra(AlarmIntentContract.EXTRA_MINUTES_EARLY, minutesEarly)
                putExtra(AlarmIntentContract.EXTRA_PEAK_MOTION, evaluation.peakScore)
                putExtra(AlarmIntentContract.EXTRA_ALARM_HOUR, alarm.hour)
                putExtra(AlarmIntentContract.EXTRA_ALARM_MINUTE, alarm.minute)
                if (alarm.label.isNotBlank()) {
                    putExtra(AlarmIntentContract.EXTRA_ALARM_LABEL, alarm.label)
                }
                putExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
            }
            ContextCompat.startForegroundService(this, ringIntent)
            stopMonitoringAndSelf()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun startForegroundSpecialUse(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                AlarmNotificationHelper.NOTIFICATION_ID_SMART,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(AlarmNotificationHelper.NOTIFICATION_ID_SMART, notification)
        }
    }

    private fun acquireMonitorWakeLock(timeoutMs: Long) {
        releaseMonitorWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        monitorWakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Budzik:SmartWakeMonitorWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(timeoutMs)
        }
    }

    private fun releaseMonitorWakeLock() {
        runCatching {
            if (monitorWakeLock?.isHeld == true) {
                monitorWakeLock?.release()
            }
        }
        monitorWakeLock = null
    }

    private fun stopMonitoringAndSelf() {
        sensorManager.unregisterListener(this)
        releaseMonitorWakeLock()
        val container = (application as BudzikApplication).container
        container.runtimeStateHolder.setSmartMonitoringStopped()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        sensorManager.unregisterListener(this)
        releaseMonitorWakeLock()
        val container = (application as BudzikApplication).container
        container.runtimeStateHolder.setSmartMonitoringStopped()
        serviceScope.cancel()
        super.onDestroy()
    }
}
