package com.jasmeet.shaderlab.snowglobe

import javazoom.jl.decoder.Bitstream
import javazoom.jl.decoder.Decoder
import javazoom.jl.decoder.SampleBuffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import shaderlab.shared.generated.resources.Res
import java.io.ByteArrayOutputStream
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

internal actual suspend fun loadSound(path: String, loop: Boolean): Sound {
    val bytes = Res.readBytes(path)
    val pcm = withContext(Dispatchers.Default) { decodeMp3(bytes) }
    return JvmSound(pcm, loop)
}

internal class Pcm(val format: AudioFormat, val data: ByteArray)

/** Java has no MP3 decoder of its own. */
internal fun decodeMp3(mp3: ByteArray): Pcm {
    val stream = Bitstream(mp3.inputStream())
    val decoder = Decoder()
    val out = ByteArrayOutputStream()
    while (true) {
        val header = stream.readFrame() ?: break
        val frame = decoder.decodeFrame(header, stream) as SampleBuffer
        for (i in 0 until frame.bufferLength) {
            val sample = frame.buffer[i].toInt()
            out.write(sample)
            out.write(sample shr 8)
        }
        stream.closeFrame()
    }
    return Pcm(AudioFormat(decoder.outputFrequency.toFloat(), 16, decoder.outputChannels, true, false), out.toByteArray())
}

private class JvmSound(private val pcm: Pcm, private val loop: Boolean) : Sound {
    // opened on first play, so a silent globe never takes an audio line
    private var clip: Clip? = null

    override fun play() {
        val clip = clip ?: openClip() ?: return
        if (clip.isRunning) return
        if (loop) clip.loop(Clip.LOOP_CONTINUOUSLY) else clip.start()
    }

    // null on a machine with no audio output
    private fun openClip(): Clip? = runCatching {
        AudioSystem.getClip().apply { open(pcm.format, pcm.data, 0, pcm.data.size) }
    }.getOrNull()?.also { clip = it }

    override fun pause() {
        clip?.stop()
    }

    override fun stop() {
        clip?.run {
            stop()
            framePosition = 0
        }
    }

    override fun release() {
        clip?.close()
    }
}
