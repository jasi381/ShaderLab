package com.jasmeet.shaderlab.snowglobe

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberMotionSensor(): MotionSensor? {
    val context = LocalContext.current
    return remember(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { Accelerometer(manager, it) }
    }
}

private class Accelerometer(private val manager: SensorManager, private val sensor: Sensor) : MotionSensor, SensorEventListener {
    private var onReading: (Float, Float, Float, Double) -> Unit = { _, _, _, _ -> }

    override fun start(onReading: (x: Float, y: Float, z: Float, seconds: Double) -> Unit) {
        this.onReading = onReading
        manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    override fun stop() = manager.unregisterListener(this)

    override fun onSensorChanged(event: SensorEvent) {
        val g = SensorManager.GRAVITY_EARTH
        onReading(event.values[0] / g, event.values[1] / g, event.values[2] / g, event.timestamp / 1e9)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
}

@Composable
internal actual fun rememberRumble(): (strength: Float) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        @Suppress("DEPRECATION") // its replacement needs API 31
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        return@remember { strength -> vibrator.rumble(strength) }
    }
}

private fun Vibrator.rumble(strength: Float) {
    // pause, buzz, pause, buzz...
    val timings = mutableListOf(0L, (THUMP * 1000).toLong())
    val levels = mutableListOf(0, (170 + 85 * strength).toInt())
    var end = THUMP
    for ((at, level) in SettlingTicks) {
        timings += ((at - end) * 1000).toLong()
        timings += 24L
        levels += 0
        levels += (255 * level).toInt()
        end = at + 0.024f
    }
    when {
        Build.VERSION.SDK_INT < 26 -> @Suppress("DEPRECATION") vibrate(timings.toLongArray(), -1)
        else -> {
            val effect = VibrationEffect.createWaveform(timings.toLongArray(), levels.toIntArray(), -1)
            if (Build.VERSION.SDK_INT >= 33) {
                // touch feedback is turned down on many phones; this is part of the scene, like its sound
                vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
            } else {
                vibrate(effect)
            }
        }
    }
}
