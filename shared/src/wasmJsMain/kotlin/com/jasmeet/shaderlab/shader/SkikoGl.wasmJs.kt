@file:JsModule("./skiko.mjs")
@file:OptIn(ExperimentalWasmJsInterop::class)

package com.jasmeet.shaderlab.shader

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsModule

/** Skia's table of WebGL contexts (Emscripten's GL object). Skiko has it too, but keeps it internal. */
internal external val GL: GlContexts

internal external interface GlContexts : JsAny {
    val currentContext: GlContext?
    fun createContext(canvas: JsAny, attributes: JsAny): Int
    fun makeContextCurrent(handle: Int): Boolean
}

internal external interface GlContext : JsAny {
    val handle: Int
}
