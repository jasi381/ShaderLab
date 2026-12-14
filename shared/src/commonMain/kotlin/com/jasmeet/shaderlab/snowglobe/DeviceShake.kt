package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.sqrt

/** The phone's accelerometer. */
internal interface MotionSensor {
    /** Readings are in g, gravity included, about 50 times a second. */
    fun start(onReading: (x: Float, y: Float, z: Float, seconds: Double) -> Unit)
    fun stop()
}

/** Null where there is nothing to shake: desktop, web, and simulators. */
@Composable
internal expect fun rememberMotionSensor(): MotionSensor?

private const val JOLT = 1.1f // g on top of gravity; walking with the phone stays under 0.5
private const val HARD_JOLT = 2.7f
private const val GAP = 0.14 // seconds: one swing of the hand is one jolt

/** Turns accelerometer readings into jolts with a strength from 0 to 1. */
internal class JoltDetector(private val onJolt: (strength: Float) -> Unit) {
    private var last = Double.NEGATIVE_INFINITY

    fun read(x: Float, y: Float, z: Float, seconds: Double) {
        val force = sqrt(x * x + y * y + z * z) - 1
        if (force < JOLT || seconds - last < GAP) return
        last = seconds
        onJolt(((force - JOLT) / (HARD_JOLT - JOLT)).coerceAtMost(1f))
    }
}

/** Reports jolts while the screen is in front and [enabled]. */
@Composable
internal fun DeviceShakeEffect(sensor: MotionSensor, enabled: Boolean, onJolt: (strength: Float) -> Unit) {
    val currentOnJolt by rememberUpdatedState(onJolt)
    val detector = remember { JoltDetector { currentOnJolt(it) } }
    LifecycleResumeEffect(sensor, enabled) {
        if (enabled) sensor.start(detector::read)
        onPauseOrDispose { sensor.stop() }
    }
}

/**
 * Vibrates for a jolt of the given strength (0..1): one hard thump, then [SettlingTicks] while the snow comes
 * down. Compose's own haptics are made for buttons and too faint for this.
 */
@Composable
internal expect fun rememberRumble(): (strength: Float) -> Unit

internal const val THUMP = 0.09f // seconds

/** When each tick comes (seconds after the jolt) and how strong it is. */
internal val SettlingTicks = listOf(0.24f to 0.7f, 0.38f to 0.6f, 0.55f to 0.5f, 0.77f to 0.42f, 1.06f to 0.34f, 1.44f to 0.26f)
