package com.jasmeet.shaderlab.shader

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor



actual class AppShader actual constructor(sksl:String) {

    private val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    // a shader the device can't compile (e.g. "program is too large") falls back to the plain brush instead of crashing
    private val shader : RuntimeShader? = if(supported) runCatching { RuntimeShader(sksl) }
        .onFailure { Log.e("AppShader", "RuntimeShader failed to compile", it) }
        .getOrNull() else null
    private val cached : Brush = shader?.let { ShaderBrush(it) }?: SolidColor(Color(0xff1b1b2f))


    actual fun setFloat(name: String,vararg values: Float){
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader?.setFloatUniform(name, values)
        }
    }

    private var boundImage: ImageBitmap? = null

    actual fun setImage(name: String, image: ImageBitmap) {
        if (image === boundImage) return
        boundImage = image
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader?.setInputShader(name, BitmapShader(image.asAndroidBitmap(), Shader.TileMode.REPEAT, Shader.TileMode.CLAMP))
        }
    }

    actual fun brush(): Brush = cached
}