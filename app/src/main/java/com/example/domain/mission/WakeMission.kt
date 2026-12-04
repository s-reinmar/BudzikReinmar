package com.example.domain.mission

import android.hardware.SensorManager
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Optional wake-up verification mission required to dismiss an alarm.
 */
enum class WakeMissionType {
    NONE,
    MATH,
    SHAKE;

    companion object {
        fun fromName(name: String?): WakeMissionType =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class MathDifficulty {
    EASY,
    MEDIUM,
    HARD;

    companion object {
        fun fromName(name: String?): MathDifficulty =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

data class MathProblem(
    val expression: String,
    val answer: Int,
    val difficulty: MathDifficulty
)

object MathProblemGenerator {

    fun generate(
        difficulty: MathDifficulty,
        random: Random = Random.Default
    ): MathProblem {
        return when (difficulty) {
            MathDifficulty.EASY -> {
                val a = random.nextInt(3, 15)
                val b = random.nextInt(3, 15)
                MathProblem(
                    expression = "$a + $b",
                    answer = a + b,
                    difficulty = difficulty
                )
            }

            MathDifficulty.MEDIUM -> {
                if (random.nextBoolean()) {
                    val a = random.nextInt(12, 49)
                    val b = random.nextInt(11, 49)
                    MathProblem(
                        expression = "$a + $b",
                        answer = a + b,
                        difficulty = difficulty
                    )
                } else {
                    val a = random.nextInt(32, 79)
                    val b = random.nextInt(12, 30)
                    MathProblem(
                        expression = "$a − $b",
                        answer = a - b,
                        difficulty = difficulty
                    )
                }
            }

            MathDifficulty.HARD -> {
                val a = random.nextInt(4, 12)
                val b = random.nextInt(4, 12)
                val c = random.nextInt(5, 25)
                MathProblem(
                    expression = "$a × $b + $c",
                    answer = (a * b) + c,
                    difficulty = difficulty
                )
            }
        }
    }
}

/**
 * Pure accelerometer shake detector converting raw Sensor.TYPE_ACCELEROMETER (x, y, z)
 * readings into debounced shake events above a G-force threshold.
 */
class ShakeMissionDetector(
    private val thresholdG: Float = DEFAULT_SHAKE_THRESHOLD_G,
    private val minIntervalMs: Long = DEFAULT_SHAKE_COOLDOWN_MS
) {
    private var lastShakeMillis: Long = 0L

    fun processReading(
        x: Float,
        y: Float,
        z: Float,
        timestampMillis: Long
    ): Boolean {
        val totalAccel = sqrt(x * x + y * y + z * z)
        val gForce = totalAccel / SensorManager.GRAVITY_EARTH
        if (gForce >= thresholdG && (timestampMillis - lastShakeMillis) >= minIntervalMs) {
            lastShakeMillis = timestampMillis
            return true
        }
        return false
    }

    fun reset() {
        lastShakeMillis = 0L
    }

    companion object {
        const val DEFAULT_SHAKE_THRESHOLD_G = 1.80f
        const val DEFAULT_SHAKE_COOLDOWN_MS = 280L
        const val DEFAULT_SHAKE_TARGET_COUNT = 10
    }
}
