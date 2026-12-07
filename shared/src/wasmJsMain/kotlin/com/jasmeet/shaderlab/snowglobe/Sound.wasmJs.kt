@file:OptIn(ExperimentalWasmJsInterop::class)

package com.jasmeet.shaderlab.snowglobe

import shaderlab.shared.generated.resources.Res
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny

internal actual suspend fun loadSound(path: String, loop: Boolean): Sound {
    val audio = createAudio(Res.getUri(path), loop)
    return object : Sound {
        override fun play() = playAudio(audio)
        override fun pause() = pauseAudio(audio)
        override fun stop() = stopAudio(audio)
        override fun release() = pauseAudio(audio)
    }
}

// preload none: visitors who never turn the sound on don't download it
private fun createAudio(url: String, loop: Boolean): JsAny =
    js("{ const a = new Audio(); a.preload = 'none'; a.loop = loop; a.src = url; return a; }")

// play() rejects when the browser blocks it or a pause() comes first
private fun playAudio(audio: JsAny): Unit = js("{ audio.play().catch(() => {}); }")

private fun pauseAudio(audio: JsAny): Unit = js("{ audio.pause(); }")

private fun stopAudio(audio: JsAny): Unit = js("{ audio.pause(); audio.currentTime = 0; }")
