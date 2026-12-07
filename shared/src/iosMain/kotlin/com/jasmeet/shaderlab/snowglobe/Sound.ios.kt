package com.jasmeet.shaderlab.snowglobe

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSURL
import shaderlab.shared.generated.resources.Res

@OptIn(ExperimentalForeignApi::class)
internal actual suspend fun loadSound(path: String, loop: Boolean): Sound {
    val player = AVAudioPlayer(contentsOfURL = NSURL(string = Res.getUri(path)), error = null)
    player.numberOfLoops = if (loop) -1 else 0
    return object : Sound {
        override fun play() {
            player.play()
        }

        override fun pause() = player.pause()

        override fun stop() {
            player.stop()
            player.currentTime = 0.0
        }

        override fun release() = player.stop()
    }
}
