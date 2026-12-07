package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException

internal interface Sound {
    /** Plays from the current position; does nothing if already playing. */
    fun play()
    fun pause()

    /** Stops and goes back to the start. */
    fun stop()
    fun release()
}

/** Loads an MP3 from composeResources, e.g. "files/song.mp3". */
internal expect suspend fun loadSound(path: String, loop: Boolean): Sound

/** Null until loaded, and stays null if the sound can't be loaded: the globe works without it. */
@Composable
internal fun rememberSound(path: String, loop: Boolean): State<Sound?> =
    produceState<Sound?>(null, path, loop) {
        val sound = try {
            loadSound(path, loop)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("Could not load $path: $e")
            null
        }
        value = sound
        awaitDispose { sound?.release() }
    }
