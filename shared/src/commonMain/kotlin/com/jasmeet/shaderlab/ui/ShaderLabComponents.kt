package com.jasmeet.shaderlab.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.ic_back
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val SpaceBackground = Color(0xFF05060A)
internal val GlassSurface = Color(0xBA0B0D14)
internal val GlassElevated = Color(0xD9121622)
internal val GlassBorder = Color.White.copy(alpha = 0.14f)
internal val AccentColor = Color(0xFF00F5D4)
internal val AccentContainer = Color(0x3800F5D4)
internal val AccentSelectedSurface = Color(0xE60B2429)
internal val AmberAccent = Color(0xFFFBBF24)
internal val AmberContainer = Color(0x33F59E0B)

/**
 * Circular glassmorphic HUD icon button shared across ShaderLab screens.
 */
@Composable
internal fun HudIconButton(
    icon: DrawableResource,
    contentDescription: String,
    size: Dp = 40.dp,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassBorder),
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Compact monospace badge used on HUD headers and shader cards.
 */
@Composable
internal fun StatusPill(
    text: String,
    accentColor: Color,
    containerColor: Color = GlassSurface,
    borderColor: Color = GlassBorder,
    showDot: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
            Text(
                text = text,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
        }
    }
}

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
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.25f) }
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

@Preview(name = "HUD Icon Button", showBackground = true, backgroundColor = 0xFF05060A)
@Composable
private fun HudIconButtonPreview() {
    Box(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(16.dp),
    ) {
        HudIconButton(
            icon = Res.drawable.ic_back,
            contentDescription = "Back",
            onClick = {},
        )
    }
}

@Preview(name = "Status Pills", showBackground = true, backgroundColor = 0xFF05060A)
@Composable
private fun StatusPillPreview() {
    Row(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusPill(
            text = "LIVE SHADER",
            accentColor = AccentColor,
            containerColor = AccentContainer,
            borderColor = AccentColor.copy(alpha = 0.45f),
        )
        StatusPill(
            text = "PLACEHOLDER",
            accentColor = AmberAccent,
            containerColor = AmberContainer,
            borderColor = AmberAccent.copy(alpha = 0.45f),
        )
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

