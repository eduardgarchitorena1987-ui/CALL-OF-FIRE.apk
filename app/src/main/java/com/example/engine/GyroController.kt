package com.example.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs

class GyroController(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val isAvailable: Boolean get() = gyroSensor != null

    @Volatile
    private var accumulatedYawRad = 0f

    @Volatile
    private var accumulatedPitchRad = 0f

    @Volatile
    var lastRawMagnitude = 0f
        private set

    private var lastTimestampNs = 0L
    private var registered = false

    fun start() {
        if (registered || gyroSensor == null) return
        lastTimestampNs = 0L
        registered = sensorManager.registerListener(
            this,
            gyroSensor,
            SensorManager.SENSOR_DELAY_GAME
        )
    }

    fun stop() {
        if (!registered) return
        sensorManager.unregisterListener(this)
        registered = false
        accumulatedYawRad = 0f
        accumulatedPitchRad = 0f
    }

    fun consumeDeltaDegrees(): Pair<Float, Float> {
        val yawDeg = Math.toDegrees(accumulatedYawRad.toDouble()).toFloat()
        val pitchDeg = Math.toDegrees(accumulatedPitchRad.toDouble()).toFloat()
        accumulatedYawRad = 0f
        accumulatedPitchRad = 0f
        return yawDeg to pitchDeg
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GYROSCOPE) return
        if (lastTimestampNs != 0L) {
            val dt = ((event.timestamp - lastTimestampNs) * 1e-9f).coerceIn(0f, 0.05f)
            val rx = event.values[0] // pitch rate around device X
            val ry = event.values[1] // yaw rate around device Y
            val rz = event.values[2]
            lastRawMagnitude = abs(rx) + abs(ry) + abs(rz)
            // Small deadzone to eliminate sensor noise drift
            val yawRate = if (abs(ry) > 0.012f) ry else 0f
            val pitchRate = if (abs(rx) > 0.012f) rx else 0f
            accumulatedYawRad -= yawRate * dt
            accumulatedPitchRad += pitchRate * dt
        }
        lastTimestampNs = event.timestamp
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
