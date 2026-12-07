package com.jasmeet.shaderlab.snowglobe

import android.media.MediaDataSource
import android.media.MediaPlayer
import shaderlab.shared.generated.resources.Res

internal actual suspend fun loadSound(path: String, loop: Boolean): Sound =
    AndroidSound(Res.readBytes(path), loop)

// shortcut: no audio focus, so it mixes with other apps' audio; request focus if that bothers people
private class AndroidSound(bytes: ByteArray, loop: Boolean) : Sound {
    // MediaPlayer throws if used before it is prepared or after release
    private var ready = false
    private var playWhenReady = false

    private val player = MediaPlayer().apply {
        setDataSource(BytesSource(bytes))
        isLooping = loop
        setOnPreparedListener {
            ready = true
            if (playWhenReady) it.start()
        }
        setOnErrorListener { _, _, _ ->
            ready = false
            true
        }
        prepareAsync()
    }

    override fun play() {
        playWhenReady = true
        if (ready) player.start()
    }

    override fun pause() {
        playWhenReady = false
        if (ready && player.isPlaying) player.pause()
    }

    override fun stop() {
        pause()
        if (ready) player.seekTo(0)
    }

    override fun release() {
        ready = false
        player.release()
    }
}

private class BytesSource(private val bytes: ByteArray) : MediaDataSource() {
    override fun getSize(): Long = bytes.size.toLong()

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position >= bytes.size) return -1
        val count = minOf(size, bytes.size - position.toInt())
        bytes.copyInto(buffer, offset, position.toInt(), position.toInt() + count)
        return count
    }

    override fun close() = Unit
}
