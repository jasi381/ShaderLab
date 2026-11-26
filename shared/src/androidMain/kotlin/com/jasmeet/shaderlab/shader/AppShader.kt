package com.jasmeet.shaderlab.shader

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor



actual class AppShader actual constructor(sksl:String) {

    private val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    private val shader : RuntimeShader? = if(supported) RuntimeShader(sksl)else null
    private val cached : Brush = shader?.let { ShaderBrush(it) }?: SolidColor(Color(0xff1b1b2f))


    actual fun setFloat(name: String,vararg values: Float){
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader?.setFloatUniform(name, values)
        }
    }

    actual fun brush(): Brush = cached
}