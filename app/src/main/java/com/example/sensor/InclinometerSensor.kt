package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.example.model.SensorEdge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

data class InclinometerReading(
    val isAvailable: Boolean = true,
    val hasLiveSample: Boolean = false,
    val rawAngleDegrees: Double = 0.0,
    val signedAngleDegrees: Double = 0.0,
    val sensorName: String = ""
)

class InclinometerSensor(context: Context) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(SensorManager::class.java)
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)

    private val tiltSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _reading = MutableStateFlow(
        InclinometerReading(
            isAvailable = tiltSensor != null,
            hasLiveSample = false,
            sensorName = tiltSensor?.name ?: ""
        )
    )
    val reading: StateFlow<InclinometerReading> = _reading.asStateFlow()

    @Volatile
    private var activeEdge: SensorEdge = SensorEdge.BOTTOM
    private var smoothedX = 0.0
    private var smoothedY = 0.0
    private var smoothedZ = 0.0
    private var hasInitialized = false
    private var isListening = false

    fun setEdge(edge: SensorEdge) {
        activeEdge = edge
        if (hasInitialized) {
            emitComputedAngle(smoothedX, smoothedY, smoothedZ)
        }
    }

    fun start() {
        val sensor = tiltSensor ?: run {
            _reading.value = InclinometerReading(isAvailable = false)
            return
        }
        if (isListening) return
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        isListening = true
    }

    fun stop() {
        if (!isListening) return
        sensorManager?.unregisterListener(this)
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0].toDouble()
        val y = event.values[1].toDouble()
        val z = event.values[2].toDouble()

        val alpha = 0.14
        if (!hasInitialized) {
            smoothedX = x
            smoothedY = y
            smoothedZ = z
            hasInitialized = true
        } else {
            smoothedX += alpha * (x - smoothedX)
            smoothedY += alpha * (y - smoothedY)
            smoothedZ += alpha * (z - smoothedZ)
        }
        emitComputedAngle(smoothedX, smoothedY, smoothedZ)
    }

    private fun emitComputedAngle(gx: Double, gy: Double, gz: Double) {
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
            ?: Surface.ROTATION_0

        // Remap device gravity vector into current display coordinates
        val (rx, ry) = when (rotation) {
            Surface.ROTATION_90 -> -gy to gx
            Surface.ROTATION_180 -> -gx to -gy
            Surface.ROTATION_270 -> gy to -gx
            else -> gx to gy
        }

        // Compute slope relative to horizontal for the chosen edge of the phone
        val angleRad = when (activeEdge) {
            SensorEdge.BOTTOM -> {
                // Bottom edge rests on roof plane; horizontal level gives rx = 0, ry = g
                atan2(rx, sqrt(ry * ry + gz * gz))
            }
            SensorEdge.SIDE -> {
                // Side edge rests on roof plane; horizontal level gives ry = 0, rx = g
                atan2(ry, sqrt(rx * rx + gz * gz))
            }
        }

        val signedDeg = Math.toDegrees(angleRad).coerceIn(-89.9, 89.9)
        _reading.value = InclinometerReading(
            isAvailable = true,
            hasLiveSample = true,
            rawAngleDegrees = abs(signedDeg),
            signedAngleDegrees = signedDeg,
            sensorName = tiltSensor?.name ?: ""
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op: low-pass smoothing handles transient sensor noise cleanly.
    }
}
