package com.example.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlin.math.abs
import kotlin.math.sqrt

class GyroController(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val isAvailable: Boolean get() = gyroSensor != null

    private val lock = Any()
    private var accumulatedYawRad = 0f
    private var accumulatedPitchRad = 0f

    // Adaptive low-pass filter & stationary bias calibration for silky-smooth micro-aiming
    private var filteredYawRate = 0f
    private var filteredPitchRate = 0f
    private var biasYaw = 0f
    private var biasPitch = 0f

    @Volatile
    var lastRawMagnitude = 0f
        private set

    private var lastTimestampNs = 0L
    private var registered = false

    @Volatile
    private var cachedRotation: Int = Surface.ROTATION_90

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshRotation()
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) refreshRotation()
        }
    }

    private fun refreshRotation() {
        cachedRotation = runCatching {
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
        }.getOrNull() ?: Surface.ROTATION_90
    }

    fun start() {
        if (registered || gyroSensor == null) return
        refreshRotation()
        runCatching { displayManager?.registerDisplayListener(displayListener, null) }
        synchronized(lock) {
            lastTimestampNs = 0L
            accumulatedYawRad = 0f
            accumulatedPitchRad = 0f
            filteredYawRate = 0f
            filteredPitchRate = 0f
        }
        registered = sensorManager.registerListener(
            this,
            gyroSensor,
            SensorManager.SENSOR_DELAY_FASTEST
        )
    }

    fun stop() {
        if (!registered) return
        sensorManager.unregisterListener(this)
        runCatching { displayManager?.unregisterDisplayListener(displayListener) }
        registered = false
        synchronized(lock) {
            accumulatedYawRad = 0f
            accumulatedPitchRad = 0f
            filteredYawRate = 0f
            filteredPitchRate = 0f
        }
    }

    fun consumeDeltaDegrees(): Pair<Float, Float> {
        synchronized(lock) {
            val yawDeg = Math.toDegrees(accumulatedYawRad.toDouble()).toFloat()
            val pitchDeg = Math.toDegrees(accumulatedPitchRad.toDouble()).toFloat()
            accumulatedYawRad = 0f
            accumulatedPitchRad = 0f
            return yawDeg to pitchDeg
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GYROSCOPE) return
        if (lastTimestampNs == 0L) {
            lastTimestampNs = event.timestamp
            return
        }
        val dt = ((event.timestamp - lastTimestampNs) * 1e-9f).coerceIn(0.0005f, 0.04f)
        lastTimestampNs = event.timestamp

        val rx = event.values[0]
        val ry = event.values[1]
        val rz = event.values[2]
        lastRawMagnitude = abs(rx) + abs(ry) + abs(rz)

        // Remap device axes according to cached landscape orientation so aiming left/right/up/down always feels natural
        val (rawYaw, rawPitch) = when (cachedRotation) {
            Surface.ROTATION_90 -> rx to ry
            Surface.ROTATION_270 -> -rx to -ry
            Surface.ROTATION_180 -> -ry to -rx
            else -> ry to rx
        }

        synchronized(lock) {
            // Auto-zero stationary drift when handheld is completely steady
            val rawSpeed = sqrt(rawYaw * rawYaw + rawPitch * rawPitch)
            if (rawSpeed < 0.014f) {
                biasYaw = biasYaw * 0.96f + rawYaw * 0.04f
                biasPitch = biasPitch * 0.96f + rawPitch * 0.04f
            }

            val adjYaw = rawYaw - biasYaw
            val adjPitch = rawPitch - biasPitch
            val speed = sqrt(adjYaw * adjYaw + adjPitch * adjPitch)

            // Soft quadratic deadzone eliminates micro-jitter without any abrupt step threshold
            val noiseFloor = 0.0035f
            val softTop = 0.018f
            val gate = when {
                speed <= noiseFloor -> 0f
                speed >= softTop -> 1f
                else -> {
                    val t = (speed - noiseFloor) / (softTop - noiseFloor)
                    t * t
                }
            }

            val gatedYaw = adjYaw * gate
            val gatedPitch = adjPitch * gate

            // Adaptive EMA smoothing: velvety smooth during slow sniper tracking, instantaneous on fast flicks
            val alpha = (0.22f + (speed / 2.0f).coerceIn(0f, 0.62f))
            filteredYawRate += (gatedYaw - filteredYawRate) * alpha
            filteredPitchRate += (gatedPitch - filteredPitchRate) * alpha

            accumulatedYawRad += filteredYawRate * dt
            accumulatedPitchRad += filteredPitchRate * dt
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
