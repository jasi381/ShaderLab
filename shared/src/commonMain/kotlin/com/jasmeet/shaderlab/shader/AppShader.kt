package com.jasmeet.shaderlab.shader

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap

expect class AppShader(sksl : String) {
    fun setFloat(name :String,vararg values: Float)
    // binds an image to a `uniform shader` child, tiled (repeat) horizontally and clamped vertically
    fun setImage(name: String, image: ImageBitmap)
    fun brush(): Brush

}