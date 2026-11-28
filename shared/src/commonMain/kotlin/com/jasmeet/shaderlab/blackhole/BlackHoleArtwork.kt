package com.jasmeet.shaderlab.blackhole

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jasmeet.shaderlab.ui.SpaceBackground
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural Gargantua-inspired black hole illustration for the placeholder preview and screen.
 */
@Composable
internal fun BlackHoleArtwork(
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "black_hole_artwork")
    val pulse by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "pulse",
        )
    } else {
        remember { mutableFloatStateOf(0.25f) }
    }

    Canvas(modifier = modifier.background(SpaceBackground)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val minDim = size.minDimension.coerceAtLeast(1f)
        val horizonRadius = minDim * 0.21f
        val shimmer = 0.88f + 0.12f * sin(pulse * 2f * PI.toFloat())

        // Ambient golden/amber relativistic glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x55F59E0B),
                    Color(0x28EA580C),
                    Color(0x0E00F5D4),
                    Color.Transparent,
                ),
                center = center,
                radius = minDim * 0.54f * (0.97f + 0.03f * shimmer),
            ),
            radius = minDim * 0.56f,
            center = center,
        )

        // Subtle deterministic starfield
        for (i in 0 until 36) {
            val angle = i * 2.39996f
            val dist = minDim * (0.28f + ((i * 37) % 100) / 100f * 0.42f)
            val starPos = Offset(
                x = center.x + cos(angle) * dist * 1.25f,
                y = center.y + sin(angle) * dist * 0.85f,
            )
            if (starPos.x in 0f..size.width && starPos.y in 0f..size.height) {
                val alpha = 0.18f + ((i * 19) % 10) / 20f
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = if (i % 5 == 0) 1.6f else 1.0f,
                    center = starPos,
                )
            }
        }

        // Tilted outer accretion & gravitationally lensed upper/lower arcs
        rotate(degrees = -11f, pivot = center) {
            // Back / lensed upper halo arc
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0x00F59E0B),
                        Color(0xAAFDE047),
                        Color(0xE6FFF7ED),
                        Color(0xAAFB923C),
                        Color(0x00EA580C),
                    ),
                ),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(center.x - horizonRadius * 1.48f, center.y - horizonRadius * 1.42f),
                size = Size(horizonRadius * 2.96f, horizonRadius * 2.84f),
                style = Stroke(width = horizonRadius * 0.24f, cap = StrokeCap.Round),
            )

            // Lensed lower warp arc
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0x00EA580C),
                        Color(0x66F59E0B),
                        Color(0x99FDE68A),
                        Color(0x66F59E0B),
                        Color(0x00EA580C),
                    ),
                ),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x - horizonRadius * 1.38f, center.y - horizonRadius * 1.25f),
                size = Size(horizonRadius * 2.76f, horizonRadius * 2.50f),
                style = Stroke(width = horizonRadius * 0.14f, cap = StrokeCap.Round),
            )

            // Event horizon shadow
            drawCircle(
                color = Color(0xFF030407),
                radius = horizonRadius,
                center = center,
            )

            // Crisp photon sphere ring
            drawCircle(
                color = Color(0xCCFEF3C7).copy(alpha = 0.72f * shimmer),
                radius = horizonRadius * 1.04f,
                center = center,
                style = Stroke(width = (horizonRadius * 0.06f).coerceAtLeast(1.5f)),
            )

            // Equatorial accretion disk crossing in front of the event horizon
            val diskWidth = horizonRadius * 4.5f
            val diskHeight = horizonRadius * 0.56f
            drawOval(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x99EA580C),
                        Color(0xE6FBBF24),
                        Color(0xFFFFFBEB),
                        Color(0xCCF59E0B),
                        Color(0x66EA580C),
                        Color.Transparent,
                    ),
                ),
                topLeft = Offset(center.x - diskWidth / 2f, center.y - diskHeight / 2f),
                size = Size(diskWidth, diskHeight),
                style = Stroke(width = horizonRadius * 0.19f),
            )

            // Inner bright Doppler-boosted filament
            val innerWidth = horizonRadius * 3.55f
            val innerHeight = horizonRadius * 0.34f
            drawOval(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFFDE047),
                        Color.White,
                        Color(0xFFF59E0B),
                        Color.Transparent,
                    ),
                ),
                topLeft = Offset(center.x - innerWidth / 2f, center.y - innerHeight / 2f),
                size = Size(innerWidth, innerHeight),
                style = Stroke(width = (horizonRadius * 0.08f).coerceAtLeast(1.5f)),
            )
        }
    }
}

@Preview(
    name = "Black Hole Artwork",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 360,
    heightDp = 240,
)
@Composable
private fun BlackHoleArtworkPreview() {
    BlackHoleArtwork(
        animate = false,
        modifier = Modifier.size(width = 360.dp, height = 240.dp),
    )
}
