package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable

@Composable
internal actual fun rememberMotionSensor(): MotionSensor? = null

@Composable
internal actual fun rememberRumble(): (strength: Float) -> Unit = {}
