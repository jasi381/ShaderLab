package com.jasmeet.shaderlab

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.jasmeet.shaderlab.snowglobe.CardName
import com.jasmeet.shaderlab.snowglobe.GlobeAir
import com.jasmeet.shaderlab.snowglobe.JoltDetector
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SnowGlobeAirTest {
    @Test
    fun `only a real shake is a jolt, and one swing is one jolt`() {
        val jolts = mutableListOf<Float>()
        val detector = JoltDetector { jolts += it }
        detector.read(0f, 1f, 0f, 0.0) // lying still
        detector.read(0.3f, 1.3f, 0.2f, 0.1) // walking
        assertTrue(jolts.isEmpty())

        detector.read(4f, 1f, 0f, 1.0)
        detector.read(4f, 1f, 0f, 1.02) // the same swing
        detector.read(0f, -2.2f, 0f, 1.2) // back again, softer
        assertEquals(2, jolts.size)
        assertEquals(1f, jolts[0])
        assertTrue(jolts[1] in 0f..0.2f)
    }

    @Test
    fun `santa leaves the globe and comes back, at any screen size`() {
        for ((w, h) in listOf(360f to 800f, 1400f to 900f)) {
            val air = GlobeAir().apply { sealed = false }
            air.resize(w, h)
            air.snow.setDock(Rect(12f, h - 60, w - 12, h - 12), newYear = false)
            val outside = (0 until 60 * 40).map { i ->
                if (i % 50 == 0) air.shake(1f)
                if (i % 70 == 0) air.snow.knock(40f)
                air.touch(Offset(i % w, 10f), Offset(i % w + 5, 20f))
                air.advance(i / 60f)
                air.santaOutside
            }
            assertTrue(outside.any { it })
            assertFalse(outside.first())
            assertTrue(outside.zipWithNext().count { (a, b) -> a && !b } >= 2)

            air.setTheme(newYear = true)
            assertFalse(air.santaOutside)
            repeat(60 * 20) { air.advance(40 + it / 60f) }
            air.snow.drop()
            repeat(60) { air.advance(60 + it / 60f) }
        }
    }

    @Test
    fun `names on the card`() {
        assertEquals("Dear Simran,", CardName.To.written(" Simran "))
        assertEquals("Dear friend,", CardName.To.written(""))
    }
}
