@file:OptIn(ExperimentalWasmJsInterop::class)

package com.jasmeet.shaderlab.shader

import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.DirectContext
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Surface
import org.jetbrains.skia.impl.use
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny

private fun newCanvas(): JsAny = js("document.createElement('canvas')")

private fun webGl2(): JsAny = js("({ alpha: 1, depth: 1, stencil: 8, antialias: 0, premultipliedAlpha: 1, enableExtensionsByDefault: 1, majorVersion: 2 })")

// kept for the next picture: browsers allow only a few WebGL contexts per page
private var gpu: Pair<Int, DirectContext>? = null

// On the CPU a picture of the globe freezes the page for 20 seconds, so it gets a small GPU context of its own.
// Compose's context can't be borrowed: Skia would lose track of its state.
internal actual suspend fun <T> withStillSurface(width: Int, height: Int, block: (Surface) -> T): T {
    val screen = GL.currentContext?.handle
    try {
        val (handle, context) = gpu ?: run {
            val handle = GL.createContext(newCanvas(), webGl2())
            check(handle != 0) { "No WebGL context for the picture" }
            GL.makeContextCurrent(handle)
            (handle to DirectContext.makeGL()).also { gpu = it }
        }
        GL.makeContextCurrent(handle)
        // WebGL can't draw into Skia's usual BGRA
        val format = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.PREMUL)
        return Surface.makeRenderTarget(context, false, format).use {
            block(it).also { _ -> context.flush() }
        }
    } finally {
        if (screen != null) GL.makeContextCurrent(screen)
    }
}
