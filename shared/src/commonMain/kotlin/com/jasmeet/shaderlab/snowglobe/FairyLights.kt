package com.jasmeet.shaderlab.snowglobe

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val SPAN = 20 // rope pieces between two nails

/** A string of bulbs: a Verlet rope that swings when the globe is turned or shaken. */
internal class FairyLights {
    private class Knot(var x: Float, var y: Float, val nailed: Boolean) {
        var oldX = x
        var oldY = y
        var length = 0f // of the piece up to the next knot
    }

    private var rope = emptyList<Knot>()
    private val wire = Path()

    /** Height of the nails. The rope swings down or up to it when the controls show or hide. */
    var hangFrom = 0f

    fun hang(width: Float, height: Float) {
        // an even number of spans keeps a nail above the globe, so the rope never hangs over it
        val count = 2 * (width / 840f).roundToInt().coerceAtLeast(1) * SPAN
        val sag = min(height * 0.075f, 64f)
        rope = List(count + 1) { i ->
            val v = (i % SPAN) / SPAN.toFloat()
            Knot(-12f + (width + 24f) * i / count, hangFrom + 4 * sag * v * (1 - v), i % SPAN == 0)
        }
        rope.zipWithNext { a, b -> a.length = hypot(b.x - a.x, b.y - a.y) }
    }

    fun step(time: Float, shake: Float, turn: Float) {
        for (k in rope) {
            if (k.nailed) {
                k.y += (hangFrom - k.y) * 0.12f
                k.oldX = k.x
                k.oldY = k.y
                continue
            }
            val vx = (k.x - k.oldX) * 0.985f
            val vy = (k.y - k.oldY) * 0.985f
            k.oldX = k.x
            k.oldY = k.y
            k.x += vx + sin(time * 1.1f + k.x * 0.01f) * 0.012f + turn * 0.15f + sin(time * 21 + k.x * 0.02f) * shake * 0.5f
            k.y += vy + 1500 * STEP * STEP + cos(time * 26 + k.x * 0.03f) * shake * 0.55f
        }
        repeat(14) {
            for (i in 0 until rope.lastIndex) {
                val a = rope[i]
                val b = rope[i + 1]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val d = hypot(dx, dy).coerceAtLeast(0.001f)
                val pull = (d - a.length) / d
                val wa = if (a.nailed) 0f else if (b.nailed) 1f else 0.5f
                val wb = if (b.nailed) 0f else if (a.nailed) 1f else 0.5f
                a.x += dx * pull * wa
                a.y += dy * pull * wa
                b.x -= dx * pull * wb
                b.y -= dy * pull * wb
            }
        }
    }

    fun draw(scope: DrawScope, view: GlobeView, newYear: Boolean) = with(scope) {
        if (rope.isEmpty()) return@with
        wire.rewind()
        rope.forEachIndexed { i, k -> if (i == 0) wire.moveTo(k.x, k.y) else wire.lineTo(k.x, k.y) }
        drawPath(wire, if (newYear) Color(0xFF8D7440) else Color(0xFF16382A), style = Stroke(2f, join = StrokeJoin.Round))

        val colors = if (newYear) NewYearLights else ChristmasLights
        val glows = if (newYear) NewYearGlows else ChristmasGlows
        val cap = if (newYear) Color(0xFFB08D4A) else Color(0xFF1D4A37)
        val s = (view.unit / 90).coerceIn(4.5f, 7.5f)
        val ball = view.ball
        val r = view.ballRadius
        for ((n, i) in (2 until rope.lastIndex step 3).withIndex()) {
            val k = rope[i]
            val next = rope[i + 1]
            val c = n % 3
            val wave = 0.5f + 0.5f * sin(view.time * 4 - n * 0.9f)
            val lit = 0.35f + 0.65f * wave * wave
            val angle = atan2(next.y - k.y, next.x - k.x) + (k.x - k.oldX) * 0.12f
            withTransform({
                translate(k.x, k.y)
                rotate(angle * 180f / PI.toFloat(), Offset.Zero)
            }) {
                drawRoundRect(cap, Offset(-s * 0.4f, 0f), Size(s * 0.8f, s * 0.8f), CornerRadius(1f))
                drawOval(colors[c], Offset(-s * 0.72f, s * 0.55f), Size(s * 1.44f, s * 2.5f))
                drawOval(Color.White, Offset(-s * 0.28f, s * 1.25f), Size(s * 0.56f, s * 1.3f), alpha = lit)
            }
            glow(glows[c], Offset(k.x, k.y + s * 1.8f), s * 6.5f, lit * 0.75f)
            // the same bulb, squeezed onto the top of the glass
            val a = (k.x - view.width / 2) / (view.width / 2) * 0.95f
            withTransform({
                translate(ball.x + sin(a) * r * 0.93f, ball.y - cos(a) * r * 0.93f)
                rotate(a * 180f / PI.toFloat(), Offset.Zero)
                scale(1f, 0.38f, Offset.Zero)
            }) {
                glow(glows[c], Offset.Zero, s * 2.6f, lit * 0.55f)
            }
        }
    }
}
