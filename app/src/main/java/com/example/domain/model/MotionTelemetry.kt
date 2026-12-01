package com.example.domain.model

enum class SleepPhase {
    DEEP_SLEEP,
    LIGHT_SLEEP,
    AWAKE
}

data class MotionSample(
    val timestampMillis: Long,
    val linearAcceleration: Float,
    val smoothedScore: Float,
    val phase: SleepPhase
)

data class SmartMonitorSnapshot(
    val isMonitoringServiceActive: Boolean = false,
    val monitoredAlarmId: Long? = null,
    val monitoredAlarmTime: String? = null,
    val windowMinutes: Int = 30,
    val currentPhase: SleepPhase = SleepPhase.DEEP_SLEEP,
    val currentMotionScore: Float = 0f,
    val peakMotionScore: Float = 0f,
    val recentSamples: List<MotionSample> = emptyList(),
    val sensorAvailable: Boolean = true
)
