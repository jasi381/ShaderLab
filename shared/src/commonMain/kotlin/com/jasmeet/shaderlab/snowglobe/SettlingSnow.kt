package com.jasmeet.shaderlab.snowglobe

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val COLUMN = 3f // width of one column of the pile, dp
private const val MAX_FLAKES = 420
private val Foil = listOf(Color(0xFFF3CF80), Color(0xFFFFF0CB), Color(0xFFC9973F))

/** Snow (Christmas) or gold foil (New Year) that falls over the screen and settles on the dock. */
internal class SettlingSnow {
    private class Flake(var x: Float, var y: Float, var vx: Float, var vy: Float, val depth: Float) {
        var sway = Random.nextFloat() * TAU
        var angle = Random.nextFloat() * TAU
        val color = Random.nextInt(3)
    }

    private class Piece(val x: Float, val height: Float, val angle: Float, val color: Int)

    private val flakes = mutableListOf<Flake>()
    private val foil = mutableListOf<Piece>()
    private var dock = Rect.Zero
    private var pile = FloatArray(0)
    private val drift = Path()

    /** Where snow can settle; an empty rect when the controls are hidden. */
    fun setDock(rect: Rect, newYear: Boolean) {
        if (rect == dock) return
        val resized = rect.size != dock.size
        dock = rect
        if (resized) settle(newYear)
    }

    /** Starts over with a thin, uneven layer. */
    fun settle(newYear: Boolean) {
        pile = if (dock.isEmpty) FloatArray(0) else FloatArray(ceil(dock.width / COLUMN).toInt() + 1) { i ->
            val edge = min(i * COLUMN, dock.width - i * COLUMN)
            if (edge < 12) 0f else smooth((edge - 12) / 40) * (4f + 1.4f * sin(i * 0.13f) + sin(i * 0.31f + 1))
        }
        foil.clear()
        if (newYear && pile.isNotEmpty()) repeat(60) {
            val x = 14 + Random.nextFloat() * (dock.width - 28)
            foil += Piece(x, Random.nextFloat() * pile[(x / COLUMN).toInt()], Random.nextFloat() * 3, it % 3)
        }
    }

    fun clearAir() = flakes.clear()

    /** How far the rounded end of the dock curves down at column [i]. */
    private fun curve(i: Int): Float {
        val r = dock.height / 2
        val edge = min(i * COLUMN, dock.width - i * COLUMN).coerceAtLeast(0f)
        return if (edge >= r) 0f else r - sqrt((r * r - (r - edge) * (r - edge)).coerceAtLeast(0f))
    }

    /** A shake of [strength] 0..1: snow bursts out of the globe, and most of the pile is thrown off. */
    fun burst(view: GlobeView, strength: Float) {
        // someone who keeps shaking must not fill the screen
        repeat((40 + 70 * strength).toInt().coerceAtMost(MAX_FLAKES + 180 - flakes.size)) {
            val a = Random.nextFloat() * TAU
            val speed = 90 + Random.nextFloat() * 330
            flakes += Flake(
                view.ball.x + cos(a) * view.ballRadius * 0.96f,
                view.ball.y + sin(a) * view.ballRadius * 0.96f,
                cos(a) * speed, sin(a) * speed - 130, 0.35f + Random.nextFloat() * 0.65f,
            )
        }
        throwOff(0.8f - 0.5f * strength)
    }

    /** The controls are going away, and take the ledge with them. */
    fun drop() {
        throwOff(0f)
        dock = Rect.Zero
        pile = FloatArray(0)
    }

    private fun throwOff(keep: Float) {
        pile.forEachIndexed { i, h ->
            if (h > 2 && Random.nextFloat() < 0.5f) {
                flakes += Flake(dock.left + i * COLUMN, dock.top - h, jitter() * 120, -60 - Random.nextFloat() * 190, 0.6f)
            }
            pile[i] = h * keep
        }
        foil.removeAll { Random.nextFloat() > keep }
    }

    /** A press at [x] (from the left edge of the dock) knocks the snow off there. */
    fun knock(x: Float) {
        pile.forEachIndexed { i, h ->
            val d = abs(i * COLUMN - x)
            if (d < 34 && h > 0.5f) {
                if (Random.nextFloat() < 0.7f) {
                    flakes += Flake(dock.left + i * COLUMN, dock.top + dock.height * 0.6f, jitter() * 90, 20 + Random.nextFloat() * 70, 0.6f)
                }
                pile[i] = h * smooth((d - 18) / 16)
            }
        }
        foil.removeAll { abs(it.x - x) < 30 }
    }

    fun step(view: GlobeView, newYear: Boolean) {
        if (flakes.size < MAX_FLAKES && Random.nextFloat() < STEP * view.width * 0.075f) {
            flakes += Flake(Random.nextFloat() * view.width, -8f, jitter() * 14, 0f, 0.35f + Random.nextFloat() * 0.65f)
        }
        flakes.removeAll { f ->
            val fall = (if (newYear) 62 else 48) * (0.6f + f.depth)
            f.vx *= exp(-1.5f * STEP)
            f.vy += (fall - f.vy) * 2.1f * STEP
            f.sway += STEP * 2.2f
            f.angle += STEP * if (newYear) 4 else 1
            val before = f.y
            f.x += (f.vx + sin(f.sway) * 14) * STEP
            f.y += f.vy * STEP
            landed(f, before, newYear) || f.y > view.height + 10 || f.x < -30 || f.x > view.width + 30
        }
        // too steep: a tall column spills into its neighbours
        for (i in 1 until pile.lastIndex) {
            for (side in intArrayOf(i - 1, i + 1)) {
                val slope = pile[i] - pile[side]
                if (slope > 1.9f) {
                    pile[i] -= 0.2f * slope
                    pile[side] += 0.2f * slope
                }
            }
        }
    }

    private fun landed(f: Flake, before: Float, newYear: Boolean): Boolean {
        val i = ((f.x - dock.left) / COLUMN).roundToInt()
        // small flakes are far behind the dock
        if (f.depth < 0.5f || f.vy < 0 || i <= 0 || i >= pile.lastIndex) return false
        val top = dock.top + curve(i) - pile[i]
        if (before > top + 2 || f.y < top) return false
        if (curve(i) < dock.height * 0.2f) {
            val room = 1 - pile[i] / 17
            for (j in -2..2) {
                val n = i + j
                if (n in pile.indices) pile[n] += (if (newYear) 0.12f else 0.42f) * f.depth * room * (1 - abs(j) / 3f)
            }
            if (newYear && foil.size < 190) foil += Piece(i * COLUMN, pile[i], f.angle, f.color)
        }
        return true
    }

    /** Flakes in the top half go behind the controls, so the text there stays readable. */
    fun drawFar(scope: DrawScope, view: GlobeView, newYear: Boolean) = drawFlakes(scope, newYear) { it.y < view.height / 2 }

    fun drawNear(scope: DrawScope, view: GlobeView, newYear: Boolean) {
        drawFlakes(scope, newYear) { it.y >= view.height / 2 }
        drawPile(scope, newYear)
    }

    private inline fun drawFlakes(scope: DrawScope, newYear: Boolean, visible: (Flake) -> Boolean) = with(scope) {
        for (f in flakes) {
            if (!visible(f)) continue
            if (newYear) {
                val r = 2.1f + f.depth * 2.3f
                withTransform({
                    translate(f.x, f.y)
                    rotate(f.angle * 57.3f, Offset.Zero)
                    scale(1f, abs(cos(f.sway * 1.7f)).coerceAtLeast(0.15f), Offset.Zero)
                }) { drawRect(Foil[f.color], Offset(-r, -r * 0.7f), Size(r * 2, r * 1.4f)) }
            } else {
                drawCircle(Color.White, 1.1f + f.depth * 2.5f, Offset(f.x, f.y), alpha = 0.35f + f.depth * 0.6f)
            }
        }
    }

    private fun drawPile(scope: DrawScope, newYear: Boolean) = with(scope) {
        if (pile.isEmpty()) return@with
        if (newYear) {
            for (p in foil) withTransform({
                translate(dock.left + p.x, dock.top + curve((p.x / COLUMN).toInt()) - p.height * 0.8f)
                rotate((p.angle % 0.9f - 0.45f) * 57.3f, Offset.Zero)
            }) { drawRect(Foil[p.color], Offset(-4f, -1.6f), Size(8f, 3.2f)) }
            return@with
        }
        drift.rewind()
        drift.moveTo(dock.left, dock.top + curve(0))
        pile.forEachIndexed { i, h -> drift.lineTo(dock.left + i * COLUMN, dock.top + curve(i) - h) }
        for (i in pile.indices.reversed()) {
            drift.lineTo(dock.left + i * COLUMN, dock.top + curve(i) + min(3f, pile[i] * 0.45f) * (1 + 0.35f * sin(i * 0.55f)))
        }
        drawPath(drift, Brush.verticalGradient(listOf(Color.White, Color(0xFFC9D8EE)), dock.top - 15, dock.top + 5))
    }
}
