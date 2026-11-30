package com.jasmeet.shaderlab.shader

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.asComposeShader
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder
import org.jetbrains.skia.SamplingMode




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

    private var boundImage: ImageBitmap? = null

    actual fun setImage(name: String, image: ImageBitmap) {
        if (image === boundImage) return
        boundImage = image
        val skImage = Image.makeFromBitmap(image.asSkiaBitmap())
        builder.child(name, skImage.makeShader(FilterTileMode.REPEAT, FilterTileMode.CLAMP, SamplingMode.LINEAR, null))
    }

    actual fun brush(): Brush = ShaderBrush(builder.makeShader().asComposeShader())
}