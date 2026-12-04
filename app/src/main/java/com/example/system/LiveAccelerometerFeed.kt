package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.domain.mission.ShakeMissionDetector
import com.example.domain.model.MotionSample
import com.example.domain.model.SmartSensitivity
import com.example.domain.scheduler.SmartWakeMotionAnalyzer
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Lifecycle-aware real hardware accelerometer stream for live smart-wake calibration & display.
 */
class LiveAccelerometerFeed(
    private val context: Context
) {
    private val sensorManager: SensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun isAccelerometerAvailable(): Boolean =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

    fun observeSamples(sensitivity: SmartSensitivity): Flow<MotionSample> = callbackFlow {
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            close()
            return@callbackFlow
        }

        val analyzer = SmartWakeMotionAnalyzer(sensitivity)
        var lastEmitMillis = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - lastEmitMillis < 220L) return
                lastEmitMillis = now

                val evaluation = analyzer.processReading(
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2],
                    timestampMillis = now
                )
                trySend(evaluation.sample)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    fun observeShakeEvents(): Flow<Unit> = callbackFlow {
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            close()
            return@callbackFlow
        }

        val detector = ShakeMissionDetector()

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                val detected = detector.processReading(
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2],
                    timestampMillis = now
                )
                if (detected) {
                    trySend(Unit)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
