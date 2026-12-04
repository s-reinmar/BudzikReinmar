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
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import com.example.BudzikApplication
import com.example.R
import com.example.data.local.AppSettings
import com.example.domain.mission.MathDifficulty
import com.example.domain.mission.ShakeMissionDetector
import com.example.domain.mission.WakeMissionType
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
    private var audioPauseJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var currentAlarm: Alarm? = null
    private var currentSettings: AppSettings = AppSettings()
    private var currentScheduledMillis: Long = 0L
    private var currentTriggerReason: WakeTriggerReason = WakeTriggerReason.SCHEDULED_EXACT
    private var currentMinutesEarly: Int = 0
    private var currentPeakMotion: Float = 0f
    private var currentSnoozeCount: Int = 0
    private var currentMaxSnoozeCount: Int = 0
    private var isCurrentPreview: Boolean = false

    @Volatile
    private var isMixedModeActive: Boolean = false
    @Volatile
    private var isMixedIntroComplete: Boolean = false
    @Volatile
    private var isTtsSpeaking: Boolean = false
    @Volatile
    private var mixedTargetBackgroundVolume: Float = 1.0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: AlarmIntentContract.ACTION_ALARM_TRIGGER
        when (action) {
            AlarmIntentContract.ACTION_DISMISS_ALARM -> handleDismiss(intent)
            AlarmIntentContract.ACTION_SNOOZE_ALARM -> handleSnooze(intent)
            AlarmIntentContract.ACTION_PAUSE_MISSION_AUDIO -> handlePauseMissionAudio()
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
        val snoozeCount = intent?.getIntExtra(AlarmIntentContract.EXTRA_SNOOZE_COUNT, 0) ?: 0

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
            currentSnoozeCount = snoozeCount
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
        val wakeMissionType = WakeMissionType.fromName(
            intent?.getStringExtra(AlarmIntentContract.EXTRA_WAKE_MISSION_TYPE)
        )
        val mathDifficulty = MathDifficulty.fromName(
            intent?.getStringExtra(AlarmIntentContract.EXTRA_MATH_DIFFICULTY)
        )
        val shakeTargetCount = intent?.getIntExtra(
            AlarmIntentContract.EXTRA_SHAKE_TARGET_COUNT,
            ShakeMissionDetector.DEFAULT_SHAKE_TARGET_COUNT
        )?.coerceAtLeast(1) ?: ShakeMissionDetector.DEFAULT_SHAKE_TARGET_COUNT

        val previewAlarm = Alarm(
            id = -100L,
            hour = hour,
            minute = minute,
            label = label,
            isEnabled = false,
            vibrate = vibrate,
            snoozeMinutes = snoozeMinutes,
            ringtoneUri = ringtoneUri,
            wakeMissionType = wakeMissionType,
            mathDifficulty = mathDifficulty,
            shakeTargetCount = shakeTargetCount,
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
        currentSnoozeCount = 0
        currentMaxSnoozeCount = 0
        isCurrentPreview = true

        serviceScope.launch {
            startRingingPlayback(alarm = previewAlarm, isPreview = true)
        }
    }

    private suspend fun startRingingPlayback(alarm: Alarm, isPreview: Boolean) {
        val container = (application as BudzikApplication).container
        acquireWakeLock()

        val settings = runCatching {
            container.preferencesRepository.settings.first()
        }.getOrDefault(AppSettings())
        currentSettings = settings
        val wakeMode = settings.alarmWakeMode
        val maxSnoozes = if (isPreview) 0 else settings.defaultSnoozeLimit
        currentMaxSnoozeCount = maxSnoozes
        val canSnooze = maxSnoozes <= 0 || currentSnoozeCount < maxSnoozes
        val requiresMission = alarm.wakeMissionType != WakeMissionType.NONE

        val nowCal = Calendar.getInstance()
        val spokenAnnouncement = if (wakeMode.usesPolishVoice) {
            PolishTimeSpeechFormatter.formatSpokenAnnouncement(
                hour = nowCal.get(Calendar.HOUR_OF_DAY),
                minute = nowCal.get(Calendar.MINUTE),
                label = alarm.label,
                includeGreeting = settings.ttsIncludeGreeting,
                includeLabel = settings.ttsIncludeLabel
            )
        } else {
            null
        }

        val notification = container.notificationHelper.buildAlarmNotification(
            alarmId = alarm.id,
            timeFormatted = alarm.formattedTime(),
            label = alarm.label,
            isSmartTrigger = currentTriggerReason == WakeTriggerReason.SMART_LIGHT_SLEEP,
            snoozeMinutes = alarm.snoozeMinutes,
            canSnooze = canSnooze,
            requiresMission = requiresMission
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
                spokenAnnouncement = spokenAnnouncement,
                snoozeCount = currentSnoozeCount,
                maxSnoozeCount = maxSnoozes,
                wakeMissionType = alarm.wakeMissionType,
                mathDifficulty = alarm.mathDifficulty,
                shakeTargetCount = alarm.shakeTargetCount,
                audioPauseRemainingSeconds = 0
            )
        )

        val effectiveFadeSeconds = if (isPreview) {
            minOf(alarm.smartWake.fadeInSeconds.coerceAtLeast(0), 15)
        } else {
            alarm.smartWake.fadeInSeconds.coerceAtLeast(0)
        }

        startAudioAndVibrationPlayback(
            alarm = alarm,
            settings = settings,
            effectiveFadeSeconds = effectiveFadeSeconds,
            isPreview = isPreview
        )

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

    private fun startAudioAndVibrationPlayback(
        alarm: Alarm,
        settings: AppSettings,
        effectiveFadeSeconds: Int,
        isPreview: Boolean
    ) {
        when (settings.alarmWakeMode) {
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
                    settings = settings,
                    useMediaStream = isPreview
                )
            }
            AlarmWakeMode.SOUND_AND_VOICE_PL -> {
                startMixedSoundAndVoiceWakeMode(
                    alarm = alarm,
                    fadeInSeconds = effectiveFadeSeconds,
                    settings = settings,
                    useMediaStream = isPreview
                )
            }
        }

        if (alarm.vibrate) {
            startVibration()
        } else {
            stopVibration()
        }
    }

    private fun handlePauseMissionAudio() {
        val alarm = currentAlarm ?: return
        if (audioPauseJob?.isActive == true) return
        val container = (application as BudzikApplication).container

        stopAudioAndVibration()
        audioPauseJob = serviceScope.launch {
            for (remaining in MISSION_AUDIO_PAUSE_SECONDS downTo 1) {
                container.runtimeStateHolder.updateAudioPauseRemaining(remaining)
                delay(1_000L)
            }
            container.runtimeStateHolder.updateAudioPauseRemaining(0)
            if (currentAlarm != null) {
                startAudioAndVibrationPlayback(
                    alarm = alarm,
                    settings = currentSettings,
                    effectiveFadeSeconds = 0,
                    isPreview = isCurrentPreview
                )
            }
        }
    }

    private fun startSpeakingTimeWakeMode(
        alarm: Alarm,
        fadeInSeconds: Int,
        settings: AppSettings,
        useMediaStream: Boolean
    ) {
        stopAudioOnly()
        val container = (application as BudzikApplication).container
        val startVolume = if (fadeInSeconds > 0) FADE_IN_MIN_VOLUME else 1.0f

        polishTimeSpeaker.startLoopingTimeAnnouncement(
            label = alarm.label,
            useMediaStream = useMediaStream,
            initialVolume = startVolume,
            speechRate = settings.ttsSpeechRate,
            includeLabel = settings.ttsIncludeLabel,
            includeGreeting = settings.ttsIncludeGreeting,
            repeatIntervalMs = SPEAKING_REPEAT_INTERVAL_MS
        ) { ttsAvailable ->
            serviceScope.launch {
                if (ttsAvailable) {
                    val bedStartVolume = if (fadeInSeconds > 0) 0.06f else 0.24f
                    chimeSynthesizer.start(
                        useMediaStream = useMediaStream,
                        initialVolume = bedStartVolume,
                        loop = true
                    )
                    fadeInJob?.cancel()
                    val fadeDurationMs = if (fadeInSeconds > 0) {
                        fadeInSeconds * 1000L
                    } else {
                        4_000L
                    }
                    fadeInJob = serviceScope.launch {
                        val stepMs = FADE_STEP_MS
                        val totalSteps = (fadeDurationMs / stepMs).coerceAtLeast(1L)
                        for (step in 1..totalSteps) {
                            if (!isActive) break
                            val progress = step.toFloat() / totalSteps.toFloat()
                            container.runtimeStateHolder.updateSunriseProgress(progress)
                            if (fadeInSeconds > 0) {
                                val speechVol = (FADE_IN_MIN_VOLUME + (1f - FADE_IN_MIN_VOLUME) * progress)
                                    .coerceIn(FADE_IN_MIN_VOLUME, 1.0f)
                                polishTimeSpeaker.setVolume(speechVol)
                                val bedVol = (0.06f + 0.18f * progress).coerceIn(0.06f, 0.24f)
                                chimeSynthesizer.setVolume(bedVol)
                            }
                            delay(stepMs)
                        }
                        container.runtimeStateHolder.updateSunriseProgress(1f)
                        polishTimeSpeaker.setVolume(1.0f)
                        chimeSynthesizer.setVolume(0.24f)
                    }
                } else {
                    // Seamless fallback to classic alarm sound without disturbing vibration
                    startAudioWithFadeIn(
                        ringtoneUri = alarm.ringtoneUri,
                        fadeInSeconds = fadeInSeconds,
                        useMediaStream = useMediaStream
                    )
                }
            }
        }
    }

    private fun startMixedSoundAndVoiceWakeMode(
        alarm: Alarm,
        fadeInSeconds: Int,
        settings: AppSettings,
        useMediaStream: Boolean
    ) {
        stopAudioOnly()
        val container = (application as BudzikApplication).container

        isMixedModeActive = true
        isMixedIntroComplete = false
        isTtsSpeaking = false

        val initialVolume = if (fadeInSeconds > 0) FADE_IN_MIN_VOLUME else MIXED_INTRO_STEADY_VOLUME
        mixedTargetBackgroundVolume = initialVolume

        startRingtoneOrChime(
            ringtoneUri = alarm.ringtoneUri,
            initialVolume = initialVolume,
            useMediaStream = useMediaStream
        )

        polishTimeSpeaker.startLoopingTimeAnnouncement(
            label = alarm.label,
            useMediaStream = useMediaStream,
            initialVolume = 1.0f,
            speechRate = settings.ttsSpeechRate,
            includeLabel = settings.ttsIncludeLabel,
            includeGreeting = settings.ttsIncludeGreeting,
            repeatIntervalMs = MIXED_REPEAT_INTERVAL_MS,
            initialDelayMs = MIXED_INTRO_DURATION_MS,
            onSpeechActiveChanged = { speaking ->
                if (speaking) {
                    isMixedIntroComplete = true
                }
                isTtsSpeaking = speaking
                applyMixedBackgroundVolume()
            }
        ) { ttsAvailable ->
            serviceScope.launch {
                if (!ttsAvailable) {
                    isMixedModeActive = false
                    isTtsSpeaking = false
                    applyMixedBackgroundVolume()
                }
            }
        }

        fadeInJob?.cancel()
        val fadeDurationMs = if (fadeInSeconds > 0) fadeInSeconds * 1000L else MIXED_INTRO_DURATION_MS
        val totalLoopMs = maxOf(fadeDurationMs, MIXED_INTRO_DURATION_MS)
        fadeInJob = serviceScope.launch {
            val stepMs = FADE_STEP_MS
            val totalSteps = (totalLoopMs / stepMs).coerceAtLeast(1L)
            for (step in 1..totalSteps) {
                if (!isActive) break
                val elapsedMs = step * stepMs
                if (elapsedMs >= MIXED_INTRO_DURATION_MS) {
                    isMixedIntroComplete = true
                }
                val fadeProgress = (elapsedMs.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                container.runtimeStateHolder.updateSunriseProgress(fadeProgress)
                mixedTargetBackgroundVolume = if (fadeInSeconds > 0) {
                    (FADE_IN_MIN_VOLUME + (1f - FADE_IN_MIN_VOLUME) * fadeProgress)
                        .coerceIn(FADE_IN_MIN_VOLUME, 1.0f)
                } else {
                    1.0f
                }
                applyMixedBackgroundVolume()
                delay(stepMs)
            }
            isMixedIntroComplete = true
            mixedTargetBackgroundVolume = 1.0f
            container.runtimeStateHolder.updateSunriseProgress(1f)
            applyMixedBackgroundVolume()
        }
    }

    private fun applyMixedBackgroundVolume() {
        val target = mixedTargetBackgroundVolume
        val effective = when {
            !isMixedModeActive -> target
            isTtsSpeaking -> minOf(target, MIXED_DUCKED_VOLUME)
            isMixedIntroComplete -> minOf(target, MIXED_BETWEEN_SPEECH_VOLUME)
            else -> target
        }.coerceIn(0.05f, 1.0f)
        setBackgroundAudioVolume(effective)
    }

    private fun setBackgroundAudioVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        runCatching { mediaPlayer?.setVolume(clamped, clamped) }
        chimeSynthesizer.setVolume(clamped)
    }

    private fun startAudioWithFadeIn(
        ringtoneUri: String?,
        fadeInSeconds: Int,
        useMediaStream: Boolean
    ) {
        stopAudioOnly()
        val container = (application as BudzikApplication).container

        val initialVolume = if (fadeInSeconds > 0) FADE_IN_MIN_VOLUME else 1.0f
        startRingtoneOrChime(
            ringtoneUri = ringtoneUri,
            initialVolume = initialVolume,
            useMediaStream = useMediaStream
        )

        fadeInJob?.cancel()
        val fadeDurationMs = if (fadeInSeconds > 0) fadeInSeconds * 1000L else 4_000L
        fadeInJob = serviceScope.launch {
            val stepMs = FADE_STEP_MS
            val totalSteps = (fadeDurationMs / stepMs).coerceAtLeast(1L)
            for (step in 1..totalSteps) {
                if (!isActive) break
                val progress = step.toFloat() / totalSteps.toFloat()
                container.runtimeStateHolder.updateSunriseProgress(progress)
                if (fadeInSeconds > 0) {
                    val vol = (FADE_IN_MIN_VOLUME + (1f - FADE_IN_MIN_VOLUME) * progress)
                        .coerceIn(FADE_IN_MIN_VOLUME, 1.0f)
                    setBackgroundAudioVolume(vol)
                }
                delay(stepMs)
            }
            container.runtimeStateHolder.updateSunriseProgress(1f)
            setBackgroundAudioVolume(1f)
        }
    }

    private fun startRingtoneOrChime(
        ringtoneUri: String?,
        initialVolume: Float,
        useMediaStream: Boolean
    ) {
        val container = (application as BudzikApplication).container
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
    }

    private fun startVibration() {
        val pattern = longArrayOf(0L, 450L, 650L, 450L, 1200L)
        val vibrator = resolveVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), attrs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), attrs)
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
        val snoozeCountSnapshot = currentSnoozeCount
        val maxSnoozeSnapshot = currentMaxSnoozeCount

        audioPauseJob?.cancel()
        audioPauseJob = null
        stopAudioAndVibration()
        container.runtimeStateHolder.updateRingingState(null)

        serviceScope.launch {
            val alarm = alarmSnapshot ?: if (intentAlarmId > 0L) {
                container.alarmRepository.getById(intentAlarmId)
            } else {
                null
            }
            val effectiveMax = if (maxSnoozeSnapshot > 0) {
                maxSnoozeSnapshot
            } else {
                runCatching {
                    container.preferencesRepository.settings.first().defaultSnoozeLimit
                }.getOrDefault(0)
            }
            val canSnooze = effectiveMax <= 0 || snoozeCountSnapshot < effectiveMax
            if (alarm != null && !isPreview && alarm.id > 0L && canSnooze) {
                container.alarmScheduler.scheduleSnooze(
                    alarm = alarm,
                    snoozeMinutes = alarm.snoozeMinutes,
                    snoozeCount = snoozeCountSnapshot + 1
                )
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

        audioPauseJob?.cancel()
        audioPauseJob = null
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

    private fun stopAudioOnly() {
        fadeInJob?.cancel()
        fadeInJob = null
        isMixedModeActive = false
        isMixedIntroComplete = false
        isTtsSpeaking = false
        mixedTargetBackgroundVolume = 1.0f
        polishTimeSpeaker.stop()
        chimeSynthesizer.stop()
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        mediaPlayer = null
    }

    private fun stopVibration() {
        runCatching { resolveVibrator()?.cancel() }
    }

    private fun stopAudioAndVibration() {
        stopAudioOnly()
        stopVibration()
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
        audioPauseJob?.cancel()
        audioPauseJob = null
        stopAudioAndVibration()
        polishTimeSpeaker.shutdown()
        releaseWakeLock()
        AlarmWakeLock.releaseCpuWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val FADE_IN_MIN_VOLUME = 0.10f
        private const val FADE_STEP_MS = 250L
        private const val SPEAKING_REPEAT_INTERVAL_MS = 7_000L
        private const val MIXED_INTRO_DURATION_MS = 5_000L
        private const val MIXED_REPEAT_INTERVAL_MS = 15_000L
        private const val MIXED_INTRO_STEADY_VOLUME = 0.65f
        private const val MIXED_DUCKED_VOLUME = 0.12f
        private const val MIXED_BETWEEN_SPEECH_VOLUME = 0.38f
        private const val MISSION_AUDIO_PAUSE_SECONDS = 10
    }
}
