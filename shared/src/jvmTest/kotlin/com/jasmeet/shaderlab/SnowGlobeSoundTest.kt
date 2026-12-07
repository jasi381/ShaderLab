package com.jasmeet.shaderlab

import com.jasmeet.shaderlab.snowglobe.decodeMp3
import kotlinx.coroutines.runBlocking
import shaderlab.shared.generated.resources.Res
import kotlin.test.Test
import kotlin.test.assertTrue

class SnowGlobeSoundTest {

    @Test
    fun soundsDecodeToTheirFullLength() = runBlocking {
        mapOf(
            "globe_christmas" to 59.6,
            "globe_new_year" to 58.4,
            "shake_christmas" to 2.6,
            "shake_new_year" to 2.6,
        ).forEach { (name, expected) ->
            val pcm = decodeMp3(Res.readBytes("files/$name.mp3"))
            val seconds = pcm.data.size / pcm.format.frameSize / pcm.format.sampleRate
            assertTrue(seconds in expected - 0.1..expected + 0.2, "$name is $seconds s")
            assertTrue(pcm.data.any { it != 0.toByte() }, "$name is silent")
        }
    }
}
