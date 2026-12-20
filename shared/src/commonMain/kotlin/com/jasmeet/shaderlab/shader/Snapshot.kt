package com.jasmeet.shaderlab.shader

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer

/** Draws one still frame of the shader, with the uniforms it has now, into an image. [layer] is scratch space. */
expect suspend fun AppShader.snapshot(layer: GraphicsLayer, width: Int, height: Int): ImageBitmap
