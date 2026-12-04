package com.example.system

import com.example.domain.mission.MathDifficulty
import com.example.domain.mission.ShakeMissionDetector
import com.example.domain.mission.WakeMissionType
import com.example.domain.model.AlarmWakeMode
import com.example.domain.model.MotionSample
import com.example.domain.model.SleepPhase
import com.example.domain.model.SmartMonitorSnapshot
import com.example.domain.model.WakeTriggerReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ActiveRingingState(
    val alarmId: Long,
    val label: String,
    val formattedTime: String,
    val snoozeMinutes: Int,
    val triggerReason: WakeTriggerReason,
    val minutesEarly: Int,
    val sunriseProgress: Float,
    val isPreview: Boolean,
    val wakeMode: AlarmWakeMode = AlarmWakeMode.CLASSIC_SOUND,
    val spokenAnnouncement: String? = null,
    val snoozeCount: Int = 0,
    val maxSnoozeCount: Int = 0,
    val wakeMissionType: WakeMissionType = WakeMissionType.NONE,
    val mathDifficulty: MathDifficulty = MathDifficulty.MEDIUM,
    val shakeTargetCount: Int = ShakeMissionDetector.DEFAULT_SHAKE_TARGET_COUNT,
    val audioPauseRemainingSeconds: Int = 0
) {
    val canSnooze: Boolean
        get() = maxSnoozeCount <= 0 || snoozeCount < maxSnoozeCount
}

/**
 * Shared in-process state holder bridging foreground services and Compose UI reactively.
 */
class AlarmRuntimeStateHolder {
    private val _ringingState = MutableStateFlow<ActiveRingingState?>(null)
    val ringingState: StateFlow<ActiveRingingState?> = _ringingState.asStateFlow()

    private val _smartMonitorSnapshot = MutableStateFlow(SmartMonitorSnapshot())
    val smartMonitorSnapshot: StateFlow<SmartMonitorSnapshot> = _smartMonitorSnapshot.asStateFlow()

    fun updateRingingState(state: ActiveRingingState?) {
        _ringingState.value = state
    }

    fun updateSunriseProgress(progress: Float) {
        _ringingState.update { current ->
            current?.copy(sunriseProgress = progress.coerceIn(0f, 1f))
        }
    }

    fun updateAudioPauseRemaining(seconds: Int) {
        _ringingState.update { current ->
            current?.copy(audioPauseRemainingSeconds = seconds.coerceAtLeast(0))
        }
    }

    fun setSmartMonitoringStarted(
        alarmId: Long,
        alarmTime: String,
        windowMinutes: Int,
        sensorAvailable: Boolean
    ) {
        _smartMonitorSnapshot.value = SmartMonitorSnapshot(
            isMonitoringServiceActive = true,
            monitoredAlarmId = alarmId,
            monitoredAlarmTime = alarmTime,
            windowMinutes = windowMinutes,
            currentPhase = SleepPhase.DEEP_SLEEP,
            currentMotionScore = 0f,
            peakMotionScore = 0f,
            recentSamples = emptyList(),
            sensorAvailable = sensorAvailable
        )
    }

    fun appendMotionSample(sample: MotionSample, peakScore: Float) {
        _smartMonitorSnapshot.update { current ->
            val updatedSamples = (current.recentSamples + sample).takeLast(MAX_CHART_SAMPLES)
            current.copy(
                currentPhase = sample.phase,
                currentMotionScore = sample.smoothedScore,
                peakMotionScore = peakScore,
                recentSamples = updatedSamples
            )
        }
    }

    fun setSmartMonitoringStopped() {
        _smartMonitorSnapshot.update { current ->
            current.copy(
                isMonitoringServiceActive = false,
                monitoredAlarmId = null,
                monitoredAlarmTime = null
            )
        }
    }

    companion object {
        private const val MAX_CHART_SAMPLES = 48
    }
}
