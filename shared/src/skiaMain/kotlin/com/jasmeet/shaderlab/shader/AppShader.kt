package com.jasmeet.shaderlab.shader

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeShader
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder




actual class AppShader actual  constructor(sksl: String){

    private val builder = RuntimeShaderBuilder(
        RuntimeEffect.makeForShader(sksl)
    )

    actual fun setFloat(name: String,vararg values: Float){
        when(values.size){
            1 -> builder.uniform(name,values[0])
            2 -> builder.uniform(name,values[0],values[1])
            3 -> builder.uniform(name,values[0],values[1],values[2])
            4 -> builder.uniform(name,values[0],values[1],values[2],values[3])
            else -> error("Uniform '$name': ${values.size} floats not supported")
        }
    }

    actual fun brush(): Brush = ShaderBrush(builder.makeShader().asComposeShader())
}