package com.jasmeet.shaderlab.menu

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasmeet.shaderlab.shader.AppShader
import com.jasmeet.shaderlab.shader.ShaderCanvas
import com.jasmeet.shaderlab.shader.Shaders
import com.jasmeet.shaderlab.ui.AccentColor
import com.jasmeet.shaderlab.ui.AccentContainer
import com.jasmeet.shaderlab.ui.AmberAccent
import com.jasmeet.shaderlab.ui.AmberContainer
import com.jasmeet.shaderlab.ui.GlassBorder
import com.jasmeet.shaderlab.ui.GlassElevated
import com.jasmeet.shaderlab.ui.GlassSurface
import com.jasmeet.shaderlab.ui.SpaceBackground
import com.jasmeet.shaderlab.ui.StatusPill
import com.jasmeet.shaderlab.ui.FestiveAccent
import com.jasmeet.shaderlab.ui.FestiveContainer
import com.jasmeet.shaderlab.ui.SunsetAccent
import com.jasmeet.shaderlab.ui.SunsetContainer
import org.jetbrains.compose.resources.painterResource
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.ic_arrow_forward
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class ExperimentPreviewType {
    MANDELBROT,
    BLACK_HOLE,
    OCEAN,
    SNOW_GLOBE,
}

private data class ExperimentCardSpec(
    val title: String,
    val description: String,
    val statusLabel: String,
    val categoryLabel: String,
    val actionLabel: String,
    val tags: List<String>,
    val accentColor: Color,
    val accentContainer: Color,
    val previewType: ExperimentPreviewType,
    val onClick: () -> Unit,
)

@Composable
fun MenuScreen(
    onOpenMandelbrot: () -> Unit,
    onOpenBlackHole: () -> Unit,
    onOpenOcean: () -> Unit = {},
    onOpenSnowGlobe: () -> Unit = {},
) {
    val oceanPreviewShader = remember { AppShader(Shaders.OCEAN) }
    val snowGlobePreviewShader = remember { AppShader(Shaders.SNOW_GLOBE_XMAS) }
    val mandelbrotPreviewShader = remember { AppShader(Shaders.MANDELBROT) }
    val blackHolePreviewShader = remember { AppShader(Shaders.BLACK_HOLE) }

    val experiments = listOf(
        ExperimentCardSpec(
            title = "Mandelbrot Set",
            description = "Explore infinite fractal geometry, Seahorse Valley presets, Julia set morphing, and orbital animations.",
            statusLabel = "LIVE SHADER",
            categoryLabel = "COMPLEX PLANE",
            actionLabel = "Open Explorer",
            tags = listOf("600 ITER", "4 PALETTES", "TOUCH & ZOOM"),
            accentColor = AccentColor,
            accentContainer = AccentContainer,
            previewType = ExperimentPreviewType.MANDELBROT,
            onClick = onOpenMandelbrot,
        ),
        ExperimentCardSpec(
            title = "Interstellar Black Hole",
            description = "Gargantua-inspired gravitational lensing, relativistic accretion disk, and photon-sphere distortion.",
            statusLabel = "LIVE SHADER",
            categoryLabel = "RAYMARCHING",
            actionLabel = "Open Explorer",
            tags = listOf("240 STEPS", "LENSING", "ORBIT & ZOOM"),
            accentColor = AmberAccent,
            accentContainer = AmberContainer,
            previewType = ExperimentPreviewType.BLACK_HOLE,
            onClick = onOpenBlackHole,
        ),
        ExperimentCardSpec(
            title = "Open Ocean",
            description = "Raymarched waves at sunset: drag the sun across the sky, whip up a storm, and watch the lighthouse wake up at night.",
            statusLabel = "LIVE SHADER",
            categoryLabel = "HEIGHTFIELD",
            actionLabel = "Open Explorer",
            tags = listOf("SUN GLITTER", "LIGHTHOUSE", "DRAG THE SUN"),
            accentColor = SunsetAccent,
            accentContainer = SunsetContainer,
            previewType = ExperimentPreviewType.OCEAN,
            onClick = onOpenOcean,
        ),
        ExperimentCardSpec(
            title = "Snow Globe",
            description = "A water-filled globe on your desk: Santa's sleigh circles a snowy village, or switch to a golden New Year's midnight. Tap to shake.",
            statusLabel = "LIVE SHADER",
            categoryLabel = "SDF + REFRACTION",
            actionLabel = "Open Explorer",
            tags = listOf("SANTA'S SLEIGH", "NEW YEAR MODE", "TAP TO SHAKE"),
            accentColor = FestiveAccent,
            accentContainer = FestiveContainer,
            previewType = ExperimentPreviewType.SNOW_GLOBE,
            onClick = onOpenSnowGlobe,
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBackground),
    ) {
        MenuAnimatedBackground(
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MenuTopHeader(
                modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
            )

            Spacer(Modifier.height(22.dp))

            Column(
                modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
            ) {
                Text(
                    text = "Select a Simulation",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Real-time GPU fragment shaders crafted for Android, Desktop, and iOS.",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }

            Spacer(Modifier.height(18.dp))

            BoxWithConstraints(
                modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                if (maxWidth >= 700.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        experiments.forEach { spec ->
                            ShaderExperimentCard(
                                spec = spec,
                                previewShader = when (spec.previewType) {
                                    ExperimentPreviewType.MANDELBROT -> mandelbrotPreviewShader
                                    ExperimentPreviewType.BLACK_HOLE -> blackHolePreviewShader
                                    ExperimentPreviewType.OCEAN -> oceanPreviewShader
                                    ExperimentPreviewType.SNOW_GLOBE -> snowGlobePreviewShader
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        experiments.forEach { spec ->
                            ShaderExperimentCard(
                                spec = spec,
                                previewShader = when (spec.previewType) {
                                    ExperimentPreviewType.MANDELBROT -> mandelbrotPreviewShader
                                    ExperimentPreviewType.BLACK_HOLE -> blackHolePreviewShader
                                    ExperimentPreviewType.OCEAN -> oceanPreviewShader
                                    ExperimentPreviewType.SNOW_GLOBE -> snowGlobePreviewShader
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "TAP AN EXPERIMENT TO LAUNCH",
                color = Color.White.copy(alpha = 0.38f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.4.sp,
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MenuTopHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "SHADERLAB",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(AccentColor),
                    )
                    Text(
                        text = "2 LABS",
                        color = AccentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                    )
                }

                Spacer(Modifier.height(2.dp))

                Text(
                    text = "AGSL · SKSL RUNTIME SHADERS",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShaderExperimentCard(
    spec: ExperimentCardSpec,
    previewShader: AppShader,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = spec.onClick,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = GlassElevated,
        border = BorderStroke(1.dp, GlassBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                // Live preview viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp)),
                ) {
                    when (spec.previewType) {
                        ExperimentPreviewType.BLACK_HOLE -> {
                            ShaderCanvas(
                                shader = previewShader,
                                animate = true,
                                renderScale = 0.45f,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                setFloat("uAngles", 0.18f, 0.14f)
                                setFloat("uDist", 11.5f)
                                setFloat("uStepScale", 0.09f)
                            }
                        }

                        ExperimentPreviewType.OCEAN -> {
                            ShaderCanvas(
                                shader = previewShader,
                                animate = true,
                                renderScale = 0.45f,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                setFloat("uLook", 0f, -0.06f)
                                setFloat("uSun", 0.05f)
                                setFloat("uSea", 1f)
                            }
                        }

                        ExperimentPreviewType.SNOW_GLOBE -> {
                            val blankText = remember { ImageBitmap(1, 1) }
                            ShaderCanvas(
                                shader = previewShader,
                                animate = true,
                                renderScale = 0.45f,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                setImage("uText", blankText)
                                setFloat("uYaw", 0f)
                                setFloat("uShake", 0f)
                                setFloat("uTextOn", 0f)
                            }
                        }

                        ExperimentPreviewType.MANDELBROT -> {
                            ShaderCanvas(
                                shader = previewShader,
                                animate = true,
                                renderScale = 0.65f,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                setFloat("uCenter", -0.74364f, 0.13182f)
                                setFloat("uScale", 0.018f)
                                setFloat("uMaxIter", 180f)
                                setFloat("uPalette", 0f)
                                setFloat("uMode", 0f)
                                setFloat("uJuliaC", -0.7436f, 0.1318f)
                                setFloat("uOrbit", 0f)
                            }
                        }
                    }

                    // Bottom gradient scrim for seamless blend into the card surface
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color(0x990D101A),
                                    ),
                                ),
                            ),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            text = spec.statusLabel,
                            accentColor = spec.accentColor,
                            containerColor = Color(0xCC090B11),
                            borderColor = spec.accentColor.copy(alpha = 0.42f),
                        )

                        StatusPill(
                            text = spec.categoryLabel,
                            accentColor = Color.White.copy(alpha = 0.86f),
                            containerColor = Color(0xB8090B11),
                            borderColor = GlassBorder,
                            showDot = false,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = spec.title,
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = spec.description,
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )

                Spacer(Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    spec.tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = tag,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Column {
                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.08f)),
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = spec.actionLabel,
                        color = spec.accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(spec.accentContainer)
                            .border(1.dp, spec.accentColor.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_forward),
                            contentDescription = spec.actionLabel,
                            tint = spec.accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(
    name = "Menu - Phone",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun MenuScreenPhonePreview() {
    MenuScreen(
        onOpenMandelbrot = {},
        onOpenBlackHole = {},
    )
}

@Preview(
    name = "Menu - Wide",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 960,
    heightDp = 640,
)
@Composable
private fun MenuScreenWidePreview() {
    MenuScreen(
        onOpenMandelbrot = {},
        onOpenBlackHole = {},
    )
}

@Preview(name = "Menu Top Header", showBackground = true, backgroundColor = 0xFF05060A)
@Composable
private fun MenuTopHeaderPreview() {
    Box(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(16.dp),
    ) {
        MenuTopHeader()
    }
}

@Preview(
    name = "Card - Mandelbrot",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 380,
)
@Composable
private fun MandelbrotCardPreview() {
    val shader = remember { AppShader(Shaders.MANDELBROT) }
    Box(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(16.dp),
    ) {
        ShaderExperimentCard(
            spec = ExperimentCardSpec(
                title = "Mandelbrot Set",
                description = "Explore infinite fractal geometry, Seahorse Valley presets, Julia set morphing, and orbital animations.",
                statusLabel = "LIVE SHADER",
                categoryLabel = "COMPLEX PLANE",
                actionLabel = "Open Explorer",
                tags = listOf("600 ITER", "4 PALETTES", "TOUCH & ZOOM"),
                accentColor = AccentColor,
                accentContainer = AccentContainer,
                previewType = ExperimentPreviewType.MANDELBROT,
                onClick = {},
            ),
            previewShader = shader,
        )
    }
}

@Preview(
    name = "Card - Black Hole",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 380,
)
@Composable
private fun BlackHoleCardPreview() {
    val shader = remember { AppShader(Shaders.BLACK_HOLE) }
    Box(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(16.dp),
    ) {
        ShaderExperimentCard(
            spec = ExperimentCardSpec(
                title = "Interstellar Black Hole",
                description = "Gargantua-inspired gravitational lensing, relativistic accretion disk, and photon-sphere distortion.",
                statusLabel = "LIVE SHADER",
                categoryLabel = "RAYMARCHING",
                actionLabel = "Open Explorer",
                tags = listOf("240 STEPS", "LENSING", "ORBIT & ZOOM"),
                accentColor = AmberAccent,
                accentContainer = AmberContainer,
                previewType = ExperimentPreviewType.BLACK_HOLE,
                onClick = {},
            ),
            previewShader = shader,
        )
    }
}

@Composable
private fun MenuAnimatedBackground(modifier: Modifier = Modifier) {
    val backdropShader = remember { AppShader(Shaders.MENU_BACKDROP) }
    val infiniteTransition = rememberInfiniteTransition(label = "menu_metal_sheen")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "metal_sheen_phase",
    )

    Box(modifier = modifier) {
        ShaderCanvas(
            shader = backdropShader,
            animate = true,
            renderScale = 0.7f,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle sweeping metallic highlight overlay (also ensures animated sheen on Android API < 33)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val angle = phase * 2f * PI.toFloat()
            val sheenCenter = Offset(
                x = size.width * (0.5f + 0.28f * cos(angle)),
                y = size.height * (0.38f + 0.18f * sin(angle)),
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x1400F5D4),
                        Color(0x0A38BDF8),
                        Color.Transparent,
                    ),
                    center = sheenCenter,
                    radius = size.maxDimension * 0.62f,
                ),
                radius = size.maxDimension * 0.62f,
                center = sheenCenter,
            )
        }
    }
}

@Preview(
    name = "Menu Animated Background",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun MenuAnimatedBackgroundPreview() {
    MenuAnimatedBackground(modifier = Modifier.fillMaxSize())
}


