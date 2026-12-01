package com.example.ui.smartwake

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AlarmRepository
import com.example.domain.model.Alarm
import com.example.domain.model.MotionSample
import com.example.domain.model.SleepPhase
import com.example.domain.model.SmartSensitivity
import com.example.domain.scheduler.AlarmTimeCalculator
import com.example.system.AlarmRuntimeStateHolder
import com.example.system.LiveAccelerometerFeed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn

data class SmartWakeUiState(
    val nextSmartAlarm: Alarm? = null,
    val smartWindowRange: String? = null,
    val isServiceMonitoring: Boolean = false,
    val sensorAvailable: Boolean = true,
    val currentPhase: SleepPhase = SleepPhase.DEEP_SLEEP,
    val currentMotionScore: Float = 0f,
    val samples: List<MotionSample> = emptyList(),
    val calibrationSensitivity: SmartSensitivity = SmartSensitivity.MEDIUM
)

@OptIn(ExperimentalCoroutinesApi::class)
class SmartWakeViewModel(
    alarmRepository: AlarmRepository,
    runtimeStateHolder: AlarmRuntimeStateHolder,
    private val accelerometerFeed: LiveAccelerometerFeed
) : ViewModel() {

    private val sensitivityOverride = MutableStateFlow(SmartSensitivity.MEDIUM)

    private val liveSamplesFlow = sensitivityOverride.flatMapLatest { sensitivity ->
        accelerometerFeed.observeSamples(sensitivity)
            .scan(emptyList<MotionSample>()) { acc, sample ->
                (acc + sample).takeLast(44)
            }
    }

    val uiState: StateFlow<SmartWakeUiState> = combine(
        alarmRepository.alarms,
        runtimeStateHolder.smartMonitorSnapshot,
        liveSamplesFlow,
        sensitivityOverride
    ) { alarms, monitorSnapshot, liveSamples, sensitivity ->
        val nextSmart = alarms
            .filter { it.isEnabled && it.smartWake.enabled }
            .minByOrNull { AlarmTimeCalculator.calculateNextSchedule(it).targetTriggerMillis }

        val effectiveSamples = if (monitorSnapshot.isMonitoringServiceActive &&
            monitorSnapshot.recentSamples.isNotEmpty()
        ) {
            monitorSnapshot.recentSamples
        } else {
            liveSamples
        }

        val latest = effectiveSamples.lastOrNull()

        SmartWakeUiState(
            nextSmartAlarm = nextSmart,
            smartWindowRange = nextSmart?.let { AlarmTimeCalculator.formatSmartWindowRange(it) },
            isServiceMonitoring = monitorSnapshot.isMonitoringServiceActive,
            sensorAvailable = accelerometerFeed.isAccelerometerAvailable(),
            currentPhase = if (monitorSnapshot.isMonitoringServiceActive) {
                monitorSnapshot.currentPhase
            } else {
                latest?.phase ?: SleepPhase.DEEP_SLEEP
            },
            currentMotionScore = if (monitorSnapshot.isMonitoringServiceActive) {
                monitorSnapshot.currentMotionScore
            } else {
                latest?.smoothedScore ?: 0f
            },
            samples = effectiveSamples,
            calibrationSensitivity = nextSmart?.smartWake?.sensitivity ?: sensitivity
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SmartWakeUiState(
            sensorAvailable = accelerometerFeed.isAccelerometerAvailable()
        )
    )

    fun selectCalibrationSensitivity(sensitivity: SmartSensitivity) {
        sensitivityOverride.value = sensitivity
    }

    class Factory(
        private val alarmRepository: AlarmRepository,
        private val runtimeStateHolder: AlarmRuntimeStateHolder,
        private val accelerometerFeed: LiveAccelerometerFeed
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SmartWakeViewModel(alarmRepository, runtimeStateHolder, accelerometerFeed) as T
    }
}
