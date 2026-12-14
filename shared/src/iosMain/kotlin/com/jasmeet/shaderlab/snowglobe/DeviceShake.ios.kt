package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreHaptics.CHHapticEngine
import platform.CoreHaptics.CHHapticEvent
import platform.CoreHaptics.CHHapticEventParameter
import platform.CoreHaptics.CHHapticEventParameterIDHapticIntensity
import platform.CoreHaptics.CHHapticEventParameterIDHapticSharpness
import platform.CoreHaptics.CHHapticEventTypeHapticContinuous
import platform.CoreHaptics.CHHapticEventTypeHapticTransient
import platform.CoreHaptics.CHHapticPattern
import platform.CoreMotion.CMMotionManager
import platform.Foundation.NSOperationQueue

@Composable
internal actual fun rememberMotionSensor(): MotionSensor? = remember {
    val manager = CMMotionManager()
    if (manager.accelerometerAvailable) Accelerometer(manager) else null
}

@OptIn(ExperimentalForeignApi::class)
private class Accelerometer(private val manager: CMMotionManager) : MotionSensor {
    override fun start(onReading: (x: Float, y: Float, z: Float, seconds: Double) -> Unit) {
        manager.accelerometerUpdateInterval = 1.0 / 50
        manager.startAccelerometerUpdatesToQueue(NSOperationQueue.mainQueue) { data, _ ->
            data?.acceleration?.useContents { onReading(x.toFloat(), y.toFloat(), z.toFloat(), data.timestamp) }
        }
    }

    override fun stop() = manager.stopAccelerometerUpdates()
}

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberRumble(): (strength: Float) -> Unit = remember {
    val engine = if (CHHapticEngine.capabilitiesForHardware().supportsHaptics) CHHapticEngine(andReturnError = null) else null
    engine?.playsHapticsOnly = true // leaves the song alone
    engine?.autoShutdownEnabled = true
    return@remember { strength ->
        engine?.startAndReturnError(null) // it stops by itself when idle or in the background
        val thump = event(0f, THUMP, 0.7f + 0.3f * strength, sharpness = 0.5f)
        val ticks = SettlingTicks.map { (at, level) -> event(at, 0f, level, sharpness = 0.8f) }
        engine?.createPlayerWithPattern(CHHapticPattern(events = listOf(thump) + ticks, parameters = emptyList<Any>(), error = null), null)
            ?.startAtTime(0.0, null)
    }
}

private fun event(at: Float, seconds: Float, intensity: Float, sharpness: Float) = CHHapticEvent(
    eventType = if (seconds > 0) CHHapticEventTypeHapticContinuous else CHHapticEventTypeHapticTransient,
    parameters = listOf(
        CHHapticEventParameter(parameterID = CHHapticEventParameterIDHapticIntensity, value = intensity),
        CHHapticEventParameter(parameterID = CHHapticEventParameterIDHapticSharpness, value = sharpness),
    ),
    relativeTime = at.toDouble(),
    duration = seconds.toDouble(),
)
