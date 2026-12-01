package com.example.domain.scheduler

import com.example.domain.model.MotionSample
import com.example.domain.model.SleepPhase
import com.example.domain.model.SmartSensitivity
import kotlin.math.sqrt

data class MotionEvaluation(
    val sample: MotionSample,
    val shouldTriggerSmartWake: Boolean,
    val peakScore: Float
)

/**
 * Pure signal-processing engine converting raw 3-axis accelerometer readings into
 * gravity-compensated motion intensity and sleep-phase classification.
 */
class SmartWakeMotionAnalyzer(
    private val sensitivity: SmartSensitivity = SmartSensitivity.MEDIUM
) {
    private var gravityInitialized = false
    private var gx = 0f
    private var gy = 0f
    private var gz = 0f
    private var smoothedScore = 0f
    private var peakScore = 0f
    private var consecutiveLightSleepHits = 0

    fun reset() {
        gravityInitialized = false
        gx = 0f
        gy = 0f
        gz = 0f
        smoothedScore = 0f
        peakScore = 0f
        consecutiveLightSleepHits = 0
    }

    fun processReading(
        x: Float,
        y: Float,
        z: Float,
        timestampMillis: Long = System.currentTimeMillis()
    ): MotionEvaluation {
        if (!gravityInitialized) {
            gx = x
            gy = y
            gz = z
            gravityInitialized = true
        } else {
            val alpha = 0.85f
            gx = alpha * gx + (1f - alpha) * x
            gy = alpha * gy + (1f - alpha) * y
            gz = alpha * gz + (1f - alpha) * z
        }

        val lx = x - gx
        val ly = y - gy
        val lz = z - gz
        val magnitude = sqrt(lx * lx + ly * ly + lz * lz)

        // Exponentially smoothed energy index (clamped for clean chart visualization)
        smoothedScore = (smoothedScore * 0.72f + magnitude * 0.28f).coerceAtMost(4.0f)
        if (smoothedScore > peakScore) {
            peakScore = smoothedScore
        }

        val threshold = sensitivity.movementThreshold
        val phase = when {
            smoothedScore >= threshold * 2.1f -> SleepPhase.AWAKE
            smoothedScore >= threshold -> SleepPhase.LIGHT_SLEEP
            else -> SleepPhase.DEEP_SLEEP
        }

        if (phase == SleepPhase.LIGHT_SLEEP || phase == SleepPhase.AWAKE) {
            consecutiveLightSleepHits += 1
        } else {
            consecutiveLightSleepHits = (consecutiveLightSleepHits - 1).coerceAtLeast(0)
        }

        val shouldTrigger = consecutiveLightSleepHits >= sensitivity.sustainedSamplesRequired

        return MotionEvaluation(
            sample = MotionSample(
                timestampMillis = timestampMillis,
                linearAcceleration = magnitude,
                smoothedScore = smoothedScore,
                phase = phase
            ),
            shouldTriggerSmartWake = shouldTrigger,
            peakScore = peakScore
        )
    }
}
