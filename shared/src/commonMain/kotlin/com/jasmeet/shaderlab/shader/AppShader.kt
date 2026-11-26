package com.jasmeet.shaderlab.shader

import androidx.compose.ui.graphics.Brush

expect class AppShader(sksl : String) {
    fun setFloat(name :String,vararg values: Float)
    fun brush(): Brush

}