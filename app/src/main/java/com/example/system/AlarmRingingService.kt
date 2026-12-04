package com.example.system

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import com.example.BudzikApplication
import com.example.R
import com.example.domain.model.Alarm
import com.example.domain.model.AlarmWakeMode
import com.example.domain.model.WakeHistoryRecord
import com.example.domain.model.WakeTriggerReason
import com.example.domain.speech.PolishTimeSpeechFormatter
import com.example.ui.ringing.AlarmRingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Foreground service responsible for alarm audio playback with gradual volume fade-in,
 * optional Polish spoken-time wake mode, vibration, wake lock, and snooze/dismiss lifecycle.
 */
class AlarmRingingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private val chimeSynthesizer = DawnChimeSynthesizer()
    private val polishTimeSpeaker by lazy { PolishTimeSpeaker(applicationContext) }
    private var fadeInJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var currentAlarm: Alarm? = null
    private var currentScheduledMillis: Long = 0L
    private var currentTriggerReason: WakeTriggerReason = WakeTriggerReason.SCHEDULED_EXACT
    private var currentMinutesEarly: Int = 0
    private var currentPeakMotion: Float = 0f
    private var isCurrentPreview: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: AlarmIntentContract.ACTION_ALARM_TRIGGER
        when (action) {
            AlarmIntentContract.ACTION_DISMISS_ALARM -> handleDismiss(intent)
            AlarmIntentContract.ACTION_SNOOZE_ALARM -> handleSnooze(intent)
            AlarmIntentContract.ACTION_PREVIEW_ALARM -> handleStartPreview(intent)
            else -> handleStartAlarm(intent)
        }
        return START_NOT_STICKY
    }

    private fun handleStartAlarm(intent: Intent?) {
        val container = (application as BudzikApplication).container
        val alarmId = intent?.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L) ?: -1L
        val scheduledMillis = intent?.getLongExtra(
            AlarmIntentContract.EXTRA_SCHEDULED_MILLIS,
            System.currentTimeMillis()
        ) ?: System.currentTimeMillis()
        val reason = WakeTriggerReason.fromName(
            intent?.getStringExtra(AlarmIntentContract.EXTRA_TRIGGER_REASON)
                ?: WakeTriggerReason.SCHEDULED_EXACT.name
        )
        val minutesEarly = intent?.getIntExtra(AlarmIntentContract.EXTRA_MINUTES_EARLY, 0) ?: 0
        val peakMotion = intent?.getFloatExtra(AlarmIntentContract.EXTRA_PEAK_MOTION, 0f) ?: 0f

        val nowCal = Calendar.getInstance()
        val fallbackHour = intent?.getIntExtra(AlarmIntentContract.EXTRA_ALARM_HOUR, -1)
            ?.takeIf { it in 0..23 } ?: nowCal.get(Calendar.HOUR_OF_DAY)
        val fallbackMinute = intent?.getIntExtra(AlarmIntentContract.EXTRA_ALARM_MINUTE, -1)
            ?.takeIf { it in 0..59 } ?: nowCal.get(Calendar.MINUTE)
        val fallbackLabel = intent?.getStringExtra(AlarmIntentContract.EXTRA_ALARM_LABEL)
            ?.takeIf { it.isNotBlank() } ?: getString(R.string.alarms_default_label)
        val fallbackSnooze = intent?.getIntExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, 10)
            ?.coerceAtLeast(1) ?: 10
        val fallbackAlarm = Alarm(
            id = alarmId,
            hour = fallbackHour,
            minute = fallbackMinute,
            label = fallbackLabel,
            snoozeMinutes = fallbackSnooze
        )

        // Acquire service WakeLock before releasing handoff WakeLock so CPU never sleeps
        acquireWakeLock()
        AlarmWakeLock.releaseCpuWakeLock()
        AlarmWakeLock.wakeScreenIfNeededOnLegacyApi(this)

        // Stop smart wake monitor if it was watching this alarm
        stopService(Intent(this, SmartWakeMonitorService::class.java))

        // Immediately enter foreground to satisfy Android 12+ foreground service requirements
        val placeholderNotification = container.notificationHelper.buildAlarmNotification(
            alarmId = alarmId,
            timeFormatted = fallbackAlarm.formattedTime(),
            label = fallbackAlarm.label,
            isSmartTrigger = reason == WakeTriggerReason.SMART_LIGHT_SLEEP,
            snoozeMinutes = fallbackAlarm.snoozeMinutes
        )
        startForegroundMediaPlayback(placeholderNotification)

        serviceScope.launch {
            val alarm = container.alarmRepository.getById(alarmId) ?: fallbackAlarm

            currentAlarm = alarm
            currentScheduledMillis = scheduledMillis
            currentTriggerReason = reason
            currentMinutesEarly = minutesEarly
            currentPeakMotion = peakMotion
            isCurrentPreview = false

            startRingingPlayback(alarm = alarm, isPreview = false)
        }
    }

    private fun handleStartPreview(intent: Intent?) {
        val container = (application as BudzikApplication).container
        val hour = intent?.getIntExtra(AlarmIntentContract.EXTRA_ALARM_HOUR, 7) ?: 7
        val minute = intent?.getIntExtra(AlarmIntentContract.EXTRA_ALARM_MINUTE, 0) ?: 0
        val label = intent?.getStringExtra(AlarmIntentContract.EXTRA_ALARM_LABEL)
            ?: getString(R.string.editor_test_alarm)
        val fadeInSeconds = intent?.getIntExtra(AlarmIntentContract.EXTRA_FADE_IN_SECONDS, 6) ?: 6
        val vibrate = intent?.getBooleanExtra(AlarmIntentContract.EXTRA_VIBRATE, true) ?: true
        val snoozeMinutes = intent?.getIntExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, 10) ?: 10
        val ringtoneUri = intent?.getStringExtra(AlarmIntentContract.EXTRA_RINGTONE_URI)

        val previewAlarm = Alarm(
            id = -100L,
            hour = hour,
            minute = minute,
            label = label,
            isEnabled = false,
            vibrate = vibrate,
            snoozeMinutes = snoozeMinutes,
            ringtoneUri = ringtoneUri,
            smartWake = com.example.domain.model.SmartWakeConfig(
                enabled = true,
                fadeInSeconds = fadeInSeconds
            )
        )

        val notification = container.notificationHelper.buildAlarmNotification(
            alarmId = previewAlarm.id,
            timeFormatted = previewAlarm.formattedTime(),
            label = previewAlarm.label,
            isSmartTrigger = true,
            snoozeMinutes = previewAlarm.snoozeMinutes
        )
        startForegroundMediaPlayback(notification)

        currentAlarm = previewAlarm
        currentScheduledMillis = System.currentTimeMillis()
        currentTriggerReason = WakeTriggerReason.PREVIEW_TEST
        currentMinutesEarly = 0
        currentPeakMotion = 0f
        isCurrentPreview = true

        serviceScope.launch {
            startRingingPlayback(alarm = previewAlarm, isPreview = true)
        }
    }

    private suspend fun startRingingPlayback(alarm: Alarm, isPreview: Boolean) {
        val container = (application as BudzikApplication).container
        acquireWakeLock()

        val wakeMode = runCatching {
            container.preferencesRepository.settings.first().alarmWakeMode
        }.getOrDefault(AlarmWakeMode.CLASSIC_SOUND)

        val nowCal = Calendar.getInstance()
        val spokenAnnouncement = if (wakeMode == AlarmWakeMode.SPEAKING_TIME_PL) {
            PolishTimeSpeechFormatter.formatSpokenAnnouncement(
                hour = nowCal.get(Calendar.HOUR_OF_DAY),
                minute = nowCal.get(Calendar.MINUTE),
                label = alarm.label,
                includeGreeting = true
            )
        } else {
            null
        }

        val notification = container.notificationHelper.buildAlarmNotification(
            alarmId = alarm.id,
            timeFormatted = alarm.formattedTime(),
            label = alarm.label,
            isSmartTrigger = currentTriggerReason == WakeTriggerReason.SMART_LIGHT_SLEEP,
            snoozeMinutes = alarm.snoozeMinutes
        )
        startForegroundMediaPlayback(notification)

        container.runtimeStateHolder.updateRingingState(
            ActiveRingingState(
                alarmId = alarm.id,
                label = alarm.label.ifBlank { getString(R.string.alarms_default_label) },
                formattedTime = alarm.formattedTime(),
                snoozeMinutes = alarm.snoozeMinutes,
                triggerReason = currentTriggerReason,
                minutesEarly = currentMinutesEarly,
                sunriseProgress = 0.08f,
                isPreview = isPreview,
                wakeMode = wakeMode,
                spokenAnnouncement = spokenAnnouncement
            )
        )

        val effectiveFadeSeconds = if (isPreview) {
            minOf(alarm.smartWake.fadeInSeconds.coerceAtLeast(4), 8)
        } else {
            alarm.smartWake.fadeInSeconds
        }

        when (wakeMode) {
            AlarmWakeMode.CLASSIC_SOUND -> {
                startAudioWithFadeIn(
                    ringtoneUri = alarm.ringtoneUri,
                    fadeInSeconds = effectiveFadeSeconds,
                    useMediaStream = isPreview
                )
            }
            AlarmWakeMode.SPEAKING_TIME_PL -> {
                startSpeakingTimeWakeMode(
                    alarm = alarm,
                    fadeInSeconds = effectiveFadeSeconds,
                    useMediaStream = isPreview
                )
            }
        }

        if (alarm.vibrate) {
            startVibration()
        }

        AlarmWakeLock.wakeScreenIfNeededOnLegacyApi(this)

        val activityIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmIntentContract.EXTRA_ALARM_TIME, alarm.formattedTime())
            putExtra(
                AlarmIntentContract.EXTRA_ALARM_LABEL,
                alarm.label.ifBlank { getString(R.string.alarms_default_label) }
            )
            putExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
        }
        runCatching { startActivity(activityIntent) }
    }

    private fun startSpeakingTimeWakeMode(
        alarm: Alarm,
        fadeInSeconds: Int,
        useMediaStream: Boolean
    ) {
        stopAudioAndVibration()
        val container = (application as BudzikApplication).container

        polishTimeSpeaker.startLoopingTimeAnnouncement(
            label = alarm.label,
            useMediaStream = useMediaStream
        ) { ttsAvailable ->
            serviceScope.launch {
                if (ttsAvailable) {
                    // Play a gentle ambient chime bed underneath the spoken Polish clock
                    chimeSynthesizer.start(
                        useMediaStream = useMediaStream,
                        initialVolume = 0.14f,
                        loop = true
                    )
                    fadeInJob?.cancel()
                    val effectiveDurationMs = (fadeInSeconds.coerceAtLeast(5) * 1000L)
                    fadeInJob = serviceScope.launch {
                        val stepMs = 350L
                        val totalSteps = (effectiveDurationMs / stepMs).coerceAtLeast(1L)
                        for (step in 1..totalSteps) {
                            if (!isActive) break
                            val progress = step.toFloat() / totalSteps.toFloat()
                            container.runtimeStateHolder.updateSunriseProgress(progress)
                            val bedVol = (0.14f + 0.08f * progress).coerceIn(0.14f, 0.22f)
                            chimeSynthesizer.setVolume(bedVol)
                            delay(stepMs)
                        }
                        container.runtimeStateHolder.updateSunriseProgress(1f)
                    }
                } else {
                    // Seamless fallback to classic alarm sound if Polish TTS data is unavailable
                    startAudioWithFadeIn(
                        ringtoneUri = alarm.ringtoneUri,
                        fadeInSeconds = fadeInSeconds,
                        useMediaStream = useMediaStream
                    )
                }
            }
        }
    }

    private fun startAudioWithFadeIn(
        ringtoneUri: String?,
        fadeInSeconds: Int,
        useMediaStream: Boolean
    ) {
        stopAudioAndVibration()
        val container = (application as BudzikApplication).container

        val initialVolume = when {
            fadeInSeconds <= 0 -> 1.0f
            useMediaStream -> 0.55f
            else -> 0.22f
        }

        val startedSystemTone = if (!ringtoneUri.isNullOrBlank()) {
            val resolvedUri = container.ringtoneCatalog.resolveRingtoneUri(ringtoneUri)
            if (resolvedUri != null) {
                runCatching {
                    val usage = if (useMediaStream) {
                        AudioAttributes.USAGE_MEDIA
                    } else {
                        AudioAttributes.USAGE_ALARM
                    }
                    val contentType = if (useMediaStream) {
                        AudioAttributes.CONTENT_TYPE_MUSIC
                    } else {
                        AudioAttributes.CONTENT_TYPE_SONIFICATION
                    }
                    val player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(usage)
                                .setContentType(contentType)
                                .build()
                        )
                        setDataSource(applicationContext, resolvedUri)
                        isLooping = true
                        setVolume(initialVolume, initialVolume)
                        setOnErrorListener { _, _, _ ->
                            chimeSynthesizer.start(
                                useMediaStream = useMediaStream,
                                initialVolume = initialVolume,
                                loop = true
                            )
                            true
                        }
                        prepare()
                        start()
                    }
                    mediaPlayer = player
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        } else {
            false
        }

        if (!startedSystemTone) {
            chimeSynthesizer.start(
                useMediaStream = useMediaStream,
                initialVolume = initialVolume,
                loop = true
            )
        }

        fadeInJob?.cancel()
        val effectiveDurationMs = (fadeInSeconds.coerceAtLeast(5) * 1000L)
        fadeInJob = serviceScope.launch {
            val stepMs = 350L
            val totalSteps = (effectiveDurationMs / stepMs).coerceAtLeast(1L)
            for (step in 1..totalSteps) {
                if (!isActive) break
                val progress = step.toFloat() / totalSteps.toFloat()
                container.runtimeStateHolder.updateSunriseProgress(progress)
                if (fadeInSeconds > 0) {
                    val vol = (initialVolume + (1f - initialVolume) * progress).coerceIn(initialVolume, 1.0f)
                    runCatching { mediaPlayer?.setVolume(vol, vol) }
                    chimeSynthesizer.setVolume(vol)
                }
                delay(stepMs)
            }
            container.runtimeStateHolder.updateSunriseProgress(1f)
            runCatching { mediaPlayer?.setVolume(1f, 1f) }
            chimeSynthesizer.setVolume(1f)
        }
    }

    private fun startVibration() {
        val pattern = longArrayOf(0L, 450L, 650L, 450L, 1200L)
        val vibrator = resolveVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, 0)
        }
    }

    private fun handleSnooze(intent: Intent?) {
        val container = (application as BudzikApplication).container
        val intentAlarmId = intent?.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L) ?: -1L
        val alarmSnapshot = currentAlarm
        val isPreview = isCurrentPreview

        stopAudioAndVibration()
        container.runtimeStateHolder.updateRingingState(null)

        serviceScope.launch {
            val alarm = alarmSnapshot ?: if (intentAlarmId > 0L) {
                container.alarmRepository.getById(intentAlarmId)
            } else {
                null
            }
            if (alarm != null && !isPreview && alarm.id > 0L) {
                container.alarmScheduler.scheduleSnooze(alarm, alarm.snoozeMinutes)
            }
            stopSelfCleanly()
        }
    }

    private fun handleDismiss(intent: Intent?) {
        val container = (application as BudzikApplication).container
        val intentAlarmId = intent?.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L) ?: -1L
        val alarmSnapshot = currentAlarm
        val isPreview = isCurrentPreview
        val scheduledMillis = currentScheduledMillis
        val reason = currentTriggerReason
        val minutesEarly = currentMinutesEarly
        val peakMotion = currentPeakMotion

        stopAudioAndVibration()
        container.runtimeStateHolder.updateRingingState(null)

        serviceScope.launch {
            val alarm = alarmSnapshot ?: if (intentAlarmId > 0L) {
                container.alarmRepository.getById(intentAlarmId)
            } else {
                null
            }
            if (alarm != null) {
                container.wakeHistoryRepository.recordWakeUp(
                    WakeHistoryRecord(
                        alarmId = alarm.id,
                        alarmLabel = alarm.label.ifBlank { getString(R.string.alarms_default_label) },
                        scheduledTimeMillis = scheduledMillis,
                        actualWakeTimeMillis = System.currentTimeMillis(),
                        minutesEarly = minutesEarly,
                        triggerReason = reason,
                        peakMotionScore = peakMotion
                    )
                )

                if (!isPreview && alarm.id > 0L) {
                    if (alarm.isRecurring) {
                        val afterMillis = if (reason == WakeTriggerReason.SMART_LIGHT_SLEEP) {
                            scheduledMillis + 60_000L
                        } else {
                            System.currentTimeMillis()
                        }
                        container.alarmScheduler.scheduleAfter(alarm, afterMillis)
                    } else {
                        container.alarmRepository.setEnabled(alarm.id, false)
                        container.alarmScheduler.cancel(alarm.id)
                    }
                }
            }
            stopSelfCleanly()
        }
    }

    private fun startForegroundMediaPlayback(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                AlarmNotificationHelper.NOTIFICATION_ID_ALARM,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(AlarmNotificationHelper.NOTIFICATION_ID_ALARM, notification)
        }
    }

    private fun stopAudioAndVibration() {
        fadeInJob?.cancel()
        fadeInJob = null
        polishTimeSpeaker.stop()
        chimeSynthesizer.stop()
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        mediaPlayer = null
        runCatching { resolveVibrator()?.cancel() }
    }

    private fun resolveVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Budzik:AlarmRingingWakeLock"
        ).apply {
            acquire(10 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun stopSelfCleanly() {
        releaseWakeLock()
        AlarmWakeLock.releaseCpuWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAudioAndVibration()
        polishTimeSpeaker.shutdown()
        releaseWakeLock()
        AlarmWakeLock.releaseCpuWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }
}
