package com.example.data.hazard

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Optional accelerometer-based bump/pothole detector.
 * Only triggers when vehicle speed >= 15 km/h and a sudden sharp vertical/3D acceleration
 * impulse (>= 1.85g above gravity) is measured, with 12-second debounce to avoid spam.
 */
class RoadShockDetector(
    context: Context,
    private val currentSpeedProvider: () -> Int,
    private val onStrongShockDetected: (peakGForce: Float) -> Unit
) {
    private val appContext = context.applicationContext
    private val sensorManager: SensorManager? by lazy {
        appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    private var started = false
    private var usingLinearAcceleration = false
    private val gravityEstimate = FloatArray(3)
    private var hasGravityEstimate = false
    private var lastTriggerMillis = 0L

    val hasHardwareSensor: Boolean by lazy {
        val sm = sensorManager ?: return@lazy false
        sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) != null ||
            sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
    }

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (currentSpeedProvider() < MIN_SPEED_KMH) return

            val ax: Float
            val ay: Float
            val az: Float
            if (usingLinearAcceleration) {
                ax = event.values[0]
                ay = event.values[1]
                az = event.values[2]
            } else {
                // High-pass filter removing Earth's gravity
                val alpha = 0.85f
                if (!hasGravityEstimate) {
                    gravityEstimate[0] = event.values[0]
                    gravityEstimate[1] = event.values[1]
                    gravityEstimate[2] = event.values[2]
                    hasGravityEstimate = true
                    return
                }
                gravityEstimate[0] = alpha * gravityEstimate[0] + (1f - alpha) * event.values[0]
                gravityEstimate[1] = alpha * gravityEstimate[1] + (1f - alpha) * event.values[1]
                gravityEstimate[2] = alpha * gravityEstimate[2] + (1f - alpha) * event.values[2]
                ax = event.values[0] - gravityEstimate[0]
                ay = event.values[1] - gravityEstimate[1]
                az = event.values[2] - gravityEstimate[2]
            }

            val linearMagMs2 = sqrt(ax * ax + ay * ay + az * az)
            val gForce = linearMagMs2 / GRAVITY_MS2
            if (gForce >= SHOCK_THRESHOLD_G) {
                val now = System.currentTimeMillis()
                if (now - lastTriggerMillis >= TRIGGER_DEBOUNCE_MS) {
                    lastTriggerMillis = now
                    onStrongShockDetected(gForce)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start() {
        if (started) return
        val sm = sensorManager ?: return
        val linear = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        val sensor = if (linear != null) {
            usingLinearAcceleration = true
            linear
        } else {
            usingLinearAcceleration = false
            sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        } ?: return

        hasGravityEstimate = false
        try {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            started = true
        } catch (_: Exception) {
            started = false
        }
    }

    fun stop() {
        if (!started) return
        started = false
        try {
            sensorManager?.unregisterListener(listener)
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val GRAVITY_MS2 = 9.80665f
        private const val SHOCK_THRESHOLD_G = 1.85f
        private const val MIN_SPEED_KMH = 15
        private const val TRIGGER_DEBOUNCE_MS = 12_000L
    }
}
