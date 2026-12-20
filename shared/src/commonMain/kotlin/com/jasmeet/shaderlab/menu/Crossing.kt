package com.jasmeet.shaderlab.menu

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/*
 * How each world comes and goes in the menu. p runs from 0 to 1, and a finger can hold it anywhere between.
 * The one coming in lies on top, cut to its entry shape. The one leaving is below, and done by p = 0.7.
 */

/** The part of the screen that has turned into this world. Covers all of it at 1. */
internal fun World.entry(p: Float, lens: Rect, screen: Size): Path = Path().apply {
    val middle = Offset(screen.width / 2, screen.height / 2)
    when (this@entry) {
        // the set's own outline, growing out of the lens
        World.MANDELBROT -> {
            val unit = lerp(lens.width / 1.3f, reach(middle, screen) / 0.43f, p.pow(1.6f))
            val at = lerp(lens.center, middle, p)
            val turn = (1 - p) * 1.2f
            fun point(x: Float, y: Float) = at + Offset((x + 0.2f) * cos(turn) - y * sin(turn), (x + 0.2f) * sin(turn) + y * cos(turn)) * unit
            for (i in 0 until 96) {
                val t = i * 2 * PI.toFloat() / 96
                val o = point(cos(t) / 2 - cos(2 * t) / 4, sin(t) / 2 - sin(2 * t) / 4)
                if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
            }
            close()
            addOval(Rect(point(-1f, 0f), unit / 4))
        }
        // a horizon opening in the middle
        World.BLACK_HOLE -> addOval(Rect(middle, reach(middle, screen) * p.pow(1.3f)))
        // the tide coming in
        World.OCEAN -> water(1 - p, p, screen)
        // the lens grows until you are inside the glass
        World.SNOW_GLOBE -> addOval(Rect(lens.center, lerp(lens.width / 2, reach(lens.center, screen), p)))
    }
}

/** What is left of this world while it goes. */
private fun World.exit(p: Float, screen: Size): Path = Path().apply {
    val middle = Offset(screen.width / 2, screen.height / 2)
    val e = gone(p)
    val round = lerp(reach(middle, screen), screen.minDimension * 0.45f, (e * 5).coerceAtMost(1f))
    when (this@exit) {
        World.MANDELBROT -> addRect(Rect(Offset.Zero, screen))
        World.BLACK_HOLE -> addOval(Rect(middle, round * (1 - e)))
        World.OCEAN -> water(e, p, screen)
        World.SNOW_GLOBE -> addOval(Rect(middle + Offset(rolled(e, screen), 0f), round))
    }
}

internal class Cut(private val world: World, private val entering: Boolean, private val p: Float, private val lens: Rect) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(if (entering) world.entry(p, lens, size) else world.exit(p, size))
}

/** Moves the picture inside its cut-out. */
internal fun GraphicsLayerScope.move(world: World, entering: Boolean, p: Float) {
    fun zoom(by: Float) {
        scaleX = by
        scaleY = by
    }
    transformOrigin = TransformOrigin.Center
    if (entering) {
        val q = 1 - p
        when (world) {
            // turned pictures are zoomed enough to still reach the corners
            World.MANDELBROT -> { zoom(1 + 1.2f * q); rotationZ = 20 * q }
            World.BLACK_HOLE -> { zoom(1 + 1.5f * q); rotationZ = -25 * q }
            World.OCEAN -> translationY = 0.15f * size.height * q
            World.SNOW_GLOBE -> zoom(1 + 0.35f * q)
        }
    } else {
        val e = gone(p)
        when (world) {
            World.MANDELBROT -> { zoom(6f.pow(e)); rotationZ = 35 * e; alpha = 1 - e * e } // the dive goes on
            World.BLACK_HOLE -> { zoom(1 - e); rotationZ = 220 * e * e } // swallowed
            World.OCEAN -> translationY = 0.3f * size.height * e // the tide goes out
            World.SNOW_GLOBE -> { // rolls off the desk
                translationX = rolled(e, size)
                rotationZ = translationX / (size.minDimension * 0.45f) * 180 / PI.toFloat()
            }
        }
    }
}

private fun gone(p: Float) = (p / 0.7f).coerceIn(0f, 1f)

private fun rolled(e: Float, screen: Size) = -(screen.width / 2 + screen.minDimension * 0.5f) * ((e - 0.25f) / 0.75f).coerceAtLeast(0f).pow(1.6f)

/** From [from] to the farthest corner. */
private fun reach(from: Offset, screen: Size) =
    hypot(max(from.x, screen.width - from.x), max(from.y, screen.height - from.y))

/** Everything below a swaying surface; [top] is 0 when it covers the screen and 1 when it is empty. */
private fun Path.water(top: Float, p: Float, screen: Size) {
    val swell = screen.height * 0.035f
    val level = lerp(-swell * 1.5f, screen.height + swell * 1.5f, top)
    // wider and deeper than the screen, so only the surface shows when it is outlined
    moveTo(-0.1f * screen.width, screen.height * 1.1f)
    for (i in -5..53) {
        val x = i / 48f
        val y = sin(x * 7 + p * 9) + 0.5f * sin(x * 13 - p * 14)
        lineTo(x * screen.width, level + swell * y)
    }
    lineTo(1.1f * screen.width, screen.height * 1.1f)
    close()
}
