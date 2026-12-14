package com.jasmeet.shaderlab.shader

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Surface

/** Lends a surface to draw a still picture on, away from the screen. */
internal expect suspend fun <T> withStillSurface(width: Int, height: Int, block: (Surface) -> T): T

// not through the layer: on Skia that draws on the CPU, on the main thread
actual suspend fun AppShader.snapshot(layer: GraphicsLayer, width: Int, height: Int): ImageBitmap {
    setFloat("uResolution", width.toFloat(), height.toFloat())
    val brush = brush()
    return withStillSurface(width, height) { surface ->
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, surface.canvas.asComposeCanvas(), Size(width.toFloat(), height.toFloat())) {
            drawRect(brush)
        }
        val bitmap = Bitmap().apply { allocN32Pixels(width, height) }
        check(surface.readPixels(bitmap, 0, 0)) { "Could not read the picture back" }
        bitmap.asComposeImageBitmap()
    }
}
