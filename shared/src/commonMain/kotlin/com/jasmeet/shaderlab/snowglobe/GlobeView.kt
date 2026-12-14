package com.jasmeet.shaderlab.snowglobe

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** The Canvas effects move in fixed steps, so they behave the same at 60 and 120 fps. */
internal const val STEP = 1f / 60f
internal const val TAU = 6.2831855f

/**
 * The shader's camera, so Canvas can draw things at the right place around the globe.
 * Sizes are in dp. The numbers match main() in SnowGlobeShaders: change them together.
 */
internal class GlobeView(var width: Float = 1f, var height: Float = 1f) {
    var time = 0f
    var yaw = 0f

    /** Screen size of one shader unit. */
    val unit get() = min(width, height * 0.8f)
    val camera get() = yaw + 0.45f * sin(time * 0.12f)

    val ball get() = Offset(width / 2, height / 2 - 0.111f * unit)
    val ballRadius get() = 0.365f * unit

    /** Camera space (x right, y up, z toward the viewer) to screen. */
    fun project(x: Float, y: Float, z: Float): Projected {
        val dy = y - 0.45f
        val dz = z - 3.7f
        val depth = (-0.75f * dy - 3.7f * dz) / 3.775f
        val up = (3.7f * dy - 0.75f * dz) / 3.775f
        val scale = 1.3f * unit / depth
        return Projected(Offset(width / 2 + x * scale, height / 2 - up * scale), scale)
    }

    fun onGlass(p: Offset) = hypot(p.x - ball.x, p.y - ball.y) < ballRadius
}

internal class Projected(val at: Offset, val scale: Float)

/** A soft light of radius 1, drawn with [glow]. Gradients, because Skia re-uploads a bitmap on every drawImage. */
internal fun glowBrush(color: Color): Brush = Brush.radialGradient(
    0f to color,
    0.18f to color.copy(alpha = 0.69f),
    0.5f to color.copy(alpha = 0.19f),
    1f to color.copy(alpha = 0f),
    center = Offset.Zero,
    radius = 1f,
)

internal fun DrawScope.glow(brush: Brush, at: Offset, radius: Float, alpha: Float) {
    if (alpha <= 0f || radius <= 0f) return
    withTransform({
        translate(at.x, at.y)
        scale(radius, radius, Offset.Zero)
    }) {
        drawCircle(brush, radius = 1f, center = Offset.Zero, alpha = alpha.coerceAtMost(1f), blendMode = BlendMode.Plus)
    }
}

internal val ChristmasLights = listOf(Color(0xFFFF4A35), Color(0xFF3FE07A), Color(0xFFFFC052))
internal val NewYearLights = listOf(Color(0xFFFFD98F), Color(0xFFFFF1D2), Color(0xFFFFC46B))
internal val ChristmasGlows = ChristmasLights.map(::glowBrush)
internal val NewYearGlows = NewYearLights.map(::glowBrush)
internal val WhiteGlow = glowBrush(Color.White)

internal fun smooth(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** Random between -0.5 and 0.5. */
internal fun jitter() = Random.nextFloat() - 0.5f
