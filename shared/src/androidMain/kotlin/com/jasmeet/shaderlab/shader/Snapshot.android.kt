package com.jasmeet.shaderlab.shader

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection

// RuntimeShader only draws on the GPU, so this has to go through a layer
actual suspend fun AppShader.snapshot(layer: GraphicsLayer, width: Int, height: Int): ImageBitmap {
    setFloat("uResolution", width.toFloat(), height.toFloat())
    layer.record(Density(1f), LayoutDirection.Ltr, IntSize(width, height)) { drawRect(brush()) }
    // the layer returns a GPU bitmap; the postcard is drawn on a software canvas, which can't read those
    return layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false).asImageBitmap()
}
