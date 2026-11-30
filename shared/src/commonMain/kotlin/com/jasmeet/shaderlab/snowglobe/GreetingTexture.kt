package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.great_vibes

// The shader wraps this texture once around the globe's base (u = angle), so it is wide and short.
private const val TEX_W = 4096
private const val TEX_H = 256

// the base is about 20x wider than the text band, the texture 16x: squeeze letters so they aren't stretched
private const val SQUEEZE = 0.82f

/**
 * Draws the greeting in Great Vibes, white on black, into a 4096x256 image for the snow globe shader.
 * It is drawn three times (front centre, and split across the back seam) with small stars between.
 */
@Composable
internal fun rememberGreetingImage(text: String, fontSizePx: Float): ImageBitmap {
    val measurer = rememberTextMeasurer()
    val family = FontFamily(Font(Res.font.great_vibes))
    return remember(text, fontSizePx, family) {
        val unit = Density(1f)
        val layout = measurer.measure(
            text = text,
            style = TextStyle(color = Color.White, fontFamily = family, fontSize = fontSizePx.sp),
            softWrap = false,
            density = unit,
        )
        val star = measurer.measure(
            text = "✦",
            style = TextStyle(color = Color.White, fontSize = 54.sp),
            density = unit,
        )
        val image = ImageBitmap(TEX_W, TEX_H)
        CanvasDrawScope().draw(unit, LayoutDirection.Ltr, Canvas(image), Size(TEX_W.toFloat(), TEX_H.toFloat())) {
            drawRect(Color.Black)
            scale(scaleX = SQUEEZE, scaleY = 1f, pivot = Offset.Zero) {
                listOf(0f, 0.5f, 1f).forEach { u ->
                    drawText(
                        layout,
                        topLeft = Offset(TEX_W * u / SQUEEZE - layout.size.width / 2f, TEX_H * 0.56f - layout.size.height / 2f),
                    )
                }
                listOf(0.25f, 0.75f).forEach { u ->
                    drawText(
                        star,
                        topLeft = Offset(TEX_W * u / SQUEEZE - star.size.width / 2f, TEX_H * 0.52f - star.size.height / 2f),
                    )
                }
            }
        }
        image
    }
}
