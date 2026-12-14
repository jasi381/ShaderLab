package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val ART_SCALE = 1.5f // pixels per dp: frost is soft, it doesn't need full density
private const val MASK_SCALE = 1 / 3f
private const val HEAL_SECONDS = 14f
private val Ice = Color(0xFFF0F8FF)

/** Frost ferns on the edges of the screen. A finger wipes them off and they slowly grow back. */
internal class Frost {
    // changes only when the picture does, so a still frost costs nothing
    private var version by mutableIntStateOf(0)
    private var art: ShaderBrush? = null
    private var artSize = Size.Zero
    private lateinit var mask: ImageBitmap // both set together with art
    private lateinit var maskCanvas: Canvas
    private var grown = 0f
    private var healing = 0f
    private var skip = false

    suspend fun prepare(width: Float, height: Float) {
        val image = withContext(Dispatchers.Default) { drawFrost(width, height) }
        mask = ImageBitmap(ceil(width * MASK_SCALE).toInt(), ceil(height * MASK_SCALE).toInt())
        maskCanvas = Canvas(mask)
        artSize = Size(image.width.toFloat(), image.height.toFloat())
        art = ShaderBrush(ImageShader(image))
        regrow()
    }

    fun regrow() {
        if (art == null) return
        grown = 0f
        healing = HEAL_SECONDS
        maskCanvas.drawRect(Rect(0f, 0f, mask.width.toFloat(), mask.height.toFloat()), Paint().apply { blendMode = BlendMode.Clear })
        version++
    }

    fun step() {
        if (art == null || healing <= 0) return
        healing -= STEP
        // 30 times a second is plenty for something this slow
        skip = !skip
        if (skip) return
        val growing = grown < 1
        grown = min(1f, grown + 2 * STEP / 3.2f)
        maskCanvas.drawRect(
            Rect(0f, 0f, mask.width.toFloat(), mask.height.toFloat()),
            Paint().apply {
                style = PaintingStyle.Stroke
                strokeWidth = min(mask.width, mask.height) * 0.62f * smooth(grown)
                color = Color.White.copy(alpha = if (growing) 0.17f else 0.014f)
            },
        )
        version++
    }

    fun wipe(from: Offset, to: Offset) {
        if (art == null) return
        maskCanvas.drawLine(
            from * MASK_SCALE,
            to * MASK_SCALE + Offset(0.01f, 0f),
            Paint().apply {
                strokeWidth = 15f
                strokeCap = StrokeCap.Round
                blendMode = BlendMode.Clear
            },
        )
        healing = HEAL_SECONDS
        version++
    }

    /** Needs its own offscreen layer: the mask cuts the frost out of whatever is already drawn. */
    fun draw(scope: DrawScope, view: GlobeView) = with(scope) {
        version
        val art = art ?: return@with
        scale(view.width / artSize.width, view.height / artSize.height, Offset.Zero) { drawRect(art, size = artSize) }
        scale(view.width / mask.width, view.height / mask.height, Offset.Zero) {
            drawImage(mask, dstSize = IntSize(mask.width, mask.height), blendMode = BlendMode.DstIn)
        }
    }
}

private fun drawFrost(width: Float, height: Float): ImageBitmap {
    val image = ImageBitmap(ceil(width * ART_SCALE).toInt(), ceil(height * ART_SCALE).toInt())
    val reach = min(width, height)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(image.width.toFloat(), image.height.toFloat())) {
        scale(ART_SCALE, ART_SCALE, Offset.Zero) {
            val haze = Array(9) { it / 8f to Color(0xFFE6F1FF).copy(alpha = 0.36f * (1 - it / 8f).pow(2.4f)) }
            val area = Size(width, height)
            drawRect(Brush.horizontalGradient(*haze, startX = 0f, endX = reach * 0.2f), size = area)
            drawRect(Brush.horizontalGradient(*haze, startX = width, endX = width - reach * 0.2f), size = area)
            drawRect(Brush.verticalGradient(*haze, startY = 0f, endY = reach * 0.2f), size = area)
            drawRect(Brush.verticalGradient(*haze, startY = height, endY = height - reach * 0.2f), size = area)

            // ferns grow inward from all the way around, longest in the corners
            val edge = 2 * (width + height)
            var p = 0f
            while (p < edge) {
                val (start, angle) = when {
                    p < width -> Offset(p, 0f) to PI / 2
                    p < width + height -> Offset(width, p - width) to PI
                    p < 2 * width + height -> Offset(2 * width + height - p, height) to -PI / 2
                    else -> Offset(0f, edge - p) to 0.0
                }
                val corner = abs(start.x / width - 0.5f) * abs(start.y / height - 0.5f) * 4
                val length = reach * (0.04f + 0.2f * Random.nextFloat().pow(1.6f) * (0.35f + corner * corner))
                fern(start, angle.toFloat() + jitter() * 1.5f, length, 0)
                p += 7 + Random.nextFloat() * 13
            }
        }
    }
    return image
}

private fun DrawScope.fern(start: Offset, direction: Float, length: Float, depth: Int) {
    val count = max(3, (length / 7).toInt())
    var at = start
    var angle = direction
    for (i in 0 until count) {
        val left = 1 - i / count.toFloat() * 0.6f
        val next = at + Offset(cos(angle), sin(angle)) * (length / count)
        drawLine(Ice, at, next, strokeWidth = max(0.5f, (1.9f - depth * 0.55f) * left), cap = StrokeCap.Round, alpha = (0.62f - depth * 0.13f) * left)
        at = next
        angle += jitter() * 0.13f
        if (depth < 2 && i > 0) {
            val branch = length * (if (depth > 0) 0.3f else 0.36f) * (1 - i / count.toFloat()) * (0.6f + Random.nextFloat() * 0.6f)
            if (branch > 4) {
                fern(at, angle + 1.02f, branch, depth + 1)
                fern(at, angle - 1.02f, branch, depth + 1)
            }
        }
    }
}
