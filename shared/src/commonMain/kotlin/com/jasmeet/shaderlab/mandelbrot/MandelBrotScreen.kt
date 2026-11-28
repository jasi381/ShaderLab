package com.jasmeet.shaderlab.mandelbrot

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasmeet.shaderlab.shader.AppShader
import com.jasmeet.shaderlab.shader.ShaderCanvas
import com.jasmeet.shaderlab.shader.Shaders
import com.jasmeet.shaderlab.ui.AccentColor
import com.jasmeet.shaderlab.ui.AccentContainer
import com.jasmeet.shaderlab.ui.AccentSelectedSurface
import com.jasmeet.shaderlab.ui.GlassBorder
import com.jasmeet.shaderlab.ui.GlassElevated
import com.jasmeet.shaderlab.ui.GlassSurface
import com.jasmeet.shaderlab.ui.HudIconButton
import com.jasmeet.shaderlab.ui.SpaceBackground
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.ic_back
import shaderlab.shared.generated.resources.ic_check
import shaderlab.shared.generated.resources.ic_explore
import shaderlab.shared.generated.resources.ic_julia
import shaderlab.shared.generated.resources.ic_orbit
import shaderlab.shared.generated.resources.ic_palette
import shaderlab.shared.generated.resources.ic_pause
import shaderlab.shared.generated.resources.ic_play
import shaderlab.shared.generated.resources.ic_reset
import shaderlab.shared.generated.resources.ic_visibility
import shaderlab.shared.generated.resources.ic_visibility_off
import shaderlab.shared.generated.resources.ic_zoom_in
import shaderlab.shared.generated.resources.ic_zoom_out
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToLong

data class Spot(
    val name: String,
    val x: Double,
    val y: Double,
    val scale: Double,
)

private data class FractalPalette(
    val id: Int,
    val name: String,
    val colors: List<Color>,
)

private enum class ControlSheet {
    NONE,
    SPOTS,
    PALETTES,
}

private const val HOME_SCALE = 3.2
private const val MAX_SCALE = 5.5

val spots = listOf(
    Spot("Full Set", -0.65, 0.0, HOME_SCALE),
    Spot("Seahorse Valley", -0.74364, 0.13182, 0.0045),
    Spot("Elephant Valley", 0.285, 0.013, 0.025),
    Spot("Mini Mandelbrot", -1.7549, 0.0, 0.045),
    Spot("Triple Spiral", -0.088, 0.654, 0.014),
    Spot("Scepter Valley", -1.25066, 0.02012, 0.008),
)

private val fractalPalettes = listOf(
    FractalPalette(0, "Cosmic", listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED), Color(0xFFF59E0B))),
    FractalPalette(1, "Inferno", listOf(Color(0xFF991B1B), Color(0xFFEA580C), Color(0xFFFDE047))),
    FractalPalette(2, "Abyssal", listOf(Color(0xFF065F46), Color(0xFF06B6D4), Color(0xFF3B82F6))),
    FractalPalette(3, "Ultraviolet", listOf(Color(0xFF86198F), Color(0xFFA855F7), Color(0xFFBAE6FD))),
)

@Composable
fun MandelbrotScreen(
    onBack: () -> Unit = {},
) {
    val shader = remember { AppShader(Shaders.MANDELBROT) }
    val scope = rememberCoroutineScope()

    var cameraJob by remember { mutableStateOf<Job?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val homeSpot = spots.first()
    var centerX by remember { mutableDoubleStateOf(homeSpot.x) }
    var centerY by remember { mutableDoubleStateOf(homeSpot.y) }
    var scale by remember { mutableDoubleStateOf(homeSpot.scale) }

    var selectedSpot by remember { mutableStateOf<Spot?>(homeSpot) }
    var selectedPaletteIndex by remember { mutableIntStateOf(0) }
    var isFlowing by remember { mutableStateOf(false) }
    var hudVisible by remember { mutableStateOf(true) }
    var activeSheet by remember { mutableStateOf(ControlSheet.NONE) }
    var hasInteracted by remember { mutableStateOf(false) }
    var isMoving by remember { mutableStateOf(false) }

    var julia by remember { mutableStateOf(false) }
    var juliaX by remember { mutableDoubleStateOf(-0.7436) }
    var juliaY by remember { mutableDoubleStateOf(0.1318) }
    var orbit by remember { mutableStateOf(false) }
    var savedCamera by remember { mutableStateOf(Triple(homeSpot.x, homeSpot.y, homeSpot.scale)) }

    // camera or Julia seed moving -> cheap low-res frames; settled for 150ms -> one full-res render
    LaunchedEffect(Unit) {
        snapshotFlow { listOf(centerX, centerY, scale, juliaX, juliaY) }
            .drop(1)
            .collectLatest {
                isMoving = true
                delay(150)
                isMoving = false
            }
    }

    fun minDimension(size: IntSize): Double =
        minOf(size.width, size.height).toDouble().coerceAtLeast(1.0)

    fun minScale(size: IntSize): Double {
        val magnitude = maxOf(abs(centerX), abs(centerY), 0.5)
        return magnitude * 1.2e-7 * minDimension(size) * 2
    }

    fun zoomAt(focus: Offset, factor: Float, size: IntSize) {
        val minDim = minDimension(size)
        val ox = (focus.x - size.width / 2.0) / minDim
        val oy = -(focus.y - size.height / 2.0) / minDim

        val newScale = (scale / factor).coerceIn(minScale(size), MAX_SCALE)

        centerX += ox * (scale - newScale)
        centerY += oy * (scale - newScale)
        scale = newScale
        selectedSpot = null
    }

    fun smoothZoomAt(focus: Offset, targetFactor: Float, size: IntSize) {
        if (size.width == 0 || size.height == 0) return
        cameraJob?.cancel()
        hasInteracted = true
        cameraJob = scope.launch {
            var prevZoom = 1f
            animate(
                initialValue = 1f,
                targetValue = targetFactor,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            ) { currentZoom, _ ->
                val step = currentZoom / prevZoom
                prevZoom = currentZoom
                zoomAt(focus, step, size)
            }
        }
    }

    suspend fun animateSegment(target: Spot, durationMillis: Int, easing: Easing) {
        val sx = centerX
        val sy = centerY
        val s0 = scale

        val logS0 = ln(s0)
        val logS1 = ln(target.scale)

        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMillis, easing = easing),
        ) { t, _ ->
            scale = exp(logS0 + (logS1 - logS0) * t)
            val f = if (abs(s0 - target.scale) < 1e-12) {
                t.toDouble()
            } else {
                (s0 - scale) / (s0 - target.scale)
            }
            centerX = sx + (target.x - sx) * f
            centerY = sy + (target.y - sy) * f
        }
    }

    fun flyTo(target: Spot) {
        cameraJob?.cancel()
        hasInteracted = true
        selectedSpot = target

        val isNearHome = abs(centerX - homeSpot.x) < 0.25 &&
            abs(centerY - homeSpot.y) < 0.25 &&
            scale >= homeSpot.scale * 0.7

        cameraJob = scope.launch {
            if (target == homeSpot) {
                val outDuration = (700 + 220 * abs(ln(homeSpot.scale / scale)))
                    .toInt()
                    .coerceIn(700, 1800)
                animateSegment(homeSpot, outDuration, FastOutSlowInEasing)
            } else {
                if (!isNearHome) {
                    val resetDuration = (650 + 180 * abs(ln(homeSpot.scale / scale)))
                        .toInt()
                        .coerceIn(650, 1400)
                    animateSegment(homeSpot, resetDuration, FastOutSlowInEasing)
                }
                val diveDuration = (900 + 220 * abs(ln(scale / target.scale)))
                    .toInt()
                    .coerceIn(1100, 2100)
                animateSegment(target, diveDuration, FastOutSlowInEasing)
            }
        }
    }

    fun toggleJulia() {
        cameraJob?.cancel()
        if (activeSheet == ControlSheet.SPOTS) {
            activeSheet = ControlSheet.NONE
        }
        if (!julia) {
            savedCamera = Triple(centerX, centerY, scale)
            juliaX = centerX
            juliaY = centerY
            centerX = 0.0
            centerY = 0.0
            scale = HOME_SCALE
            julia = true
            hasInteracted = false
        } else {
            julia = false
            orbit = false
            hasInteracted = true
            centerX = savedCamera.first
            centerY = savedCamera.second
            scale = savedCamera.third
        }
    }

    val maxIter = (100.0 + 55.0 * log2((HOME_SCALE / scale).coerceAtLeast(1.0)))
        .coerceIn(if (julia) 200.0 else 100.0, 600.0)
        .toFloat()

    val zoomFactor = (HOME_SCALE / scale).coerceAtLeast(0.1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBackground),
    ) {
        ShaderCanvas(
            shader = shader,
            animate = isFlowing || (julia && orbit),
            renderScale = if (isMoving) 0.4f else 1f,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        cameraJob?.cancel()
                        hasInteracted = true
                        selectedSpot = null

                        if (julia && !orbit) {
                            juliaX += pan.x * 0.0006
                            juliaY -= pan.y * 0.0006
                        } else {
                            val minDim = minDimension(size)
                            centerX -= pan.x * scale / minDim
                            centerY += pan.y * scale / minDim
                        }

                        if (zoom != 1f) {
                            zoomAt(centroid, zoom, size)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (activeSheet != ControlSheet.NONE) {
                                activeSheet = ControlSheet.NONE
                            } else {
                                hudVisible = !hudVisible
                            }
                        },
                        onDoubleTap = { tapOffset ->
                            smoothZoomAt(tapOffset, 2.2f, size)
                        },
                    )
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                val change = event.changes.first()
                                cameraJob?.cancel()
                                hasInteracted = true
                                zoomAt(
                                    focus = change.position,
                                    factor = if (change.scrollDelta.y < 0) 1.15f else 1f / 1.15f,
                                    size = size,
                                )
                            }
                        }
                    }
                },
        ) {
            setFloat("uCenter", centerX.toFloat(), centerY.toFloat())
            setFloat("uScale", scale.toFloat())
            setFloat("uMaxIter", if (isMoving) minOf(maxIter, 250f) else maxIter)
            setFloat("uPalette", selectedPaletteIndex.toFloat())
            setFloat("uMode", if (julia) 1f else 0f)
            setFloat("uJuliaC", juliaX.toFloat(), juliaY.toFloat())
            setFloat("uOrbit", if (orbit) 1f else 0f)
        }

        // TOP HUD
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val hudTitle = if (julia) "JULIA" else "MANDELBROT"
            val hudBadge = when {
                julia && orbit -> "ORBIT"
                else -> formatZoom(zoomFactor)
            }
            val hudSubtitle = when {
                julia && orbit -> "|c| = 0.7885 · ${maxIter.toInt()} ITER"
                julia -> "c = ${formatComplex(juliaX, juliaY, 4)}"
                else -> "${maxIter.toInt()} ITER · ${formatCoords(centerX, centerY, scale)}"
            }

            MandelbrotTopHud(
                title = hudTitle,
                badgeText = hudBadge,
                subtitle = hudSubtitle,
                onBackClick = onBack,
                onResetClick = {
                    if (julia) {
                        orbit = false
                        flyTo(Spot("Julia Center", 0.0, 0.0, HOME_SCALE))
                    } else {
                        flyTo(homeSpot)
                    }
                },
                onHideHudClick = {
                    activeSheet = ControlSheet.NONE
                    hudVisible = false
                },
            )
        }

        // ZEN MODE RESTORE BUTTON
        AnimatedVisibility(
            visible = !hudVisible,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            HudIconButton(
                icon = Res.drawable.ic_visibility,
                contentDescription = "Show controls",
                onClick = { hudVisible = true },
            )
        }

        // BOTTOM DOCK & DRAWERS
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val hintText = when {
                julia && orbit -> "Orbiting |c| = 0.7885 · Drag to pan · Pinch to zoom"
                julia -> "Drag to morph c · Pinch to zoom · Tap Orbit to animate"
                else -> "Pinch · Drag · Double-tap · Tap to hide HUD"
            }

            MandelbrotBottomDock(
                activeSheet = activeSheet,
                selectedSpot = selectedSpot,
                selectedPaletteIndex = selectedPaletteIndex,
                isFlowing = isFlowing,
                isJulia = julia,
                isOrbit = orbit,
                hintText = hintText,
                showGestureHint = !hasInteracted && activeSheet == ControlSheet.NONE,
                onZoomOut = {
                    val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                    smoothZoomAt(center, 0.5f, canvasSize)
                },
                onZoomIn = {
                    val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                    smoothZoomAt(center, 2f, canvasSize)
                },
                onToggleSpots = {
                    activeSheet = if (activeSheet == ControlSheet.SPOTS) ControlSheet.NONE else ControlSheet.SPOTS
                },
                onToggleJulia = { toggleJulia() },
                onToggleOrbit = {
                    hasInteracted = true
                    orbit = !orbit
                },
                onTogglePalettes = {
                    activeSheet = if (activeSheet == ControlSheet.PALETTES) ControlSheet.NONE else ControlSheet.PALETTES
                },
                onToggleFlow = { isFlowing = !isFlowing },
                onSelectSpot = { spot ->
                    flyTo(spot)
                    activeSheet = ControlSheet.NONE
                },
                onSelectPalette = { paletteId ->
                    selectedPaletteIndex = paletteId
                },
            )
        }
    }
}

@Composable
private fun MandelbrotTopHud(
    title: String,
    badgeText: String,
    subtitle: String,
    onBackClick: () -> Unit,
    onResetClick: () -> Unit,
    onHideHudClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HudIconButton(
                icon = Res.drawable.ic_back,
                contentDescription = "Back to menu",
                onClick = onBackClick,
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(AccentColor),
                        )
                        Text(
                            text = badgeText,
                            color = AccentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HudIconButton(
                icon = Res.drawable.ic_reset,
                contentDescription = "Reset view",
                onClick = onResetClick,
            )
            HudIconButton(
                icon = Res.drawable.ic_visibility_off,
                contentDescription = "Hide controls",
                onClick = onHideHudClick,
            )
        }
    }
}

@Composable
private fun MandelbrotBottomDock(
    activeSheet: ControlSheet,
    selectedSpot: Spot?,
    selectedPaletteIndex: Int,
    isFlowing: Boolean,
    isJulia: Boolean,
    isOrbit: Boolean,
    hintText: String,
    showGestureHint: Boolean,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onToggleSpots: () -> Unit,
    onToggleJulia: () -> Unit,
    onToggleOrbit: () -> Unit,
    onTogglePalettes: () -> Unit,
    onToggleFlow: () -> Unit,
    onSelectSpot: (Spot) -> Unit,
    onSelectPalette: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = showGestureHint,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                Text(
                    text = hintText,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = !isJulia && activeSheet == ControlSheet.SPOTS,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
        ) {
            SpotPresetCarousel(
                selectedSpot = selectedSpot,
                onSelectSpot = onSelectSpot,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        AnimatedVisibility(
            visible = activeSheet == ControlSheet.PALETTES,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
        ) {
            PalettePickerCarousel(
                selectedPaletteIndex = selectedPaletteIndex,
                onSelectPalette = onSelectPalette,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(30.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.widthIn(max = 460.dp),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DockActionButton(
                    icon = Res.drawable.ic_zoom_out,
                    contentDescription = "Zoom out",
                    isActive = false,
                    size = 36.dp,
                    onClick = onZoomOut,
                )

                DockActionButton(
                    icon = Res.drawable.ic_zoom_in,
                    contentDescription = "Zoom in",
                    isActive = false,
                    size = 36.dp,
                    onClick = onZoomIn,
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )

                if (isJulia) {
                    DockPillButton(
                        icon = Res.drawable.ic_orbit,
                        label = "Orbit",
                        isActive = isOrbit,
                        onClick = onToggleOrbit,
                    )
                } else {
                    DockPillButton(
                        icon = Res.drawable.ic_explore,
                        label = "Spots",
                        isActive = activeSheet == ControlSheet.SPOTS,
                        onClick = onToggleSpots,
                    )
                }

                DockPillButton(
                    icon = Res.drawable.ic_julia,
                    label = "Julia",
                    isActive = isJulia,
                    onClick = onToggleJulia,
                )

                DockActionButton(
                    icon = Res.drawable.ic_palette,
                    contentDescription = "Color palettes",
                    isActive = activeSheet == ControlSheet.PALETTES,
                    size = 36.dp,
                    onClick = onTogglePalettes,
                )

                DockActionButton(
                    icon = if (isFlowing) Res.drawable.ic_pause else Res.drawable.ic_play,
                    contentDescription = if (isFlowing) "Pause color flow" else "Animate color flow",
                    isActive = isFlowing,
                    size = 36.dp,
                    onClick = onToggleFlow,
                )
            }
        }
    }
}

@Composable
private fun SpotPresetCarousel(
    selectedSpot: Spot?,
    onSelectSpot: (Spot) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = 6.dp),
    ) {
        items(spots, key = { it.name }) { spot ->
            val isSelected = selectedSpot == spot
            val borderColor by animateColorAsState(
                if (isSelected) AccentColor.copy(alpha = 0.85f) else GlassBorder,
            )
            val bgColor by animateColorAsState(
                if (isSelected) AccentSelectedSurface else GlassElevated,
            )

            Surface(
                onClick = { onSelectSpot(spot) },
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column {
                        Text(
                            text = spot.name,
                            color = if (isSelected) AccentColor else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                        Text(
                            text = formatZoom(HOME_SCALE / spot.scale),
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                        )
                    }

                    if (isSelected) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_check),
                            contentDescription = "Selected",
                            tint = AccentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PalettePickerCarousel(
    selectedPaletteIndex: Int,
    onSelectPalette: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = 6.dp),
    ) {
        items(fractalPalettes, key = { it.id }) { palette ->
            val isSelected = selectedPaletteIndex == palette.id
            val borderColor by animateColorAsState(
                if (isSelected) AccentColor.copy(alpha = 0.85f) else GlassBorder,
            )

            Surface(
                onClick = { onSelectPalette(palette.id) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) AccentSelectedSurface else GlassElevated,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(palette.colors))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    )
                    Text(
                        text = palette.name,
                        color = if (isSelected) AccentColor else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DockPillButton(
    icon: DrawableResource,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        if (isActive) AccentContainer else Color.White.copy(alpha = 0.08f),
    )
    val contentColor by animateColorAsState(
        if (isActive) AccentColor else Color.White,
    )

    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (isActive) AccentColor.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun DockActionButton(
    icon: DrawableResource,
    contentDescription: String,
    isActive: Boolean,
    size: Dp = 40.dp,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        if (isActive) AccentContainer else Color.Transparent,
    )
    val tint by animateColorAsState(
        if (isActive) AccentColor else Color.White,
    )

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

private fun formatZoom(zoom: Double): String = when {
    zoom >= 1_000_000_000.0 -> "${formatDecimal(zoom / 1_000_000_000.0, 1)}B×"
    zoom >= 1_000_000.0 -> "${formatDecimal(zoom / 1_000_000.0, 1)}M×"
    zoom >= 1_000.0 -> "${formatDecimal(zoom / 1_000.0, 1)}K×"
    zoom >= 10.0 -> "${zoom.roundToLong()}×"
    else -> "${formatDecimal(zoom, 1)}×"
}

private fun formatCoords(re: Double, im: Double, scale: Double): String {
    val decimals = when {
        scale < 0.001 -> 5
        scale < 0.05 -> 4
        else -> 3
    }
    val sign = if (im >= 0) "+" else "-"
    return "${formatDecimal(re, decimals)}$sign${formatDecimal(abs(im), decimals)}i"
}

private fun formatComplex(re: Double, im: Double, decimals: Int = 4): String {
    val sign = if (im >= 0) "+" else "-"
    return "${formatDecimal(re, decimals)} $sign ${formatDecimal(abs(im), decimals)}i"
}

private fun formatDecimal(value: Double, decimals: Int): String {
    if (decimals <= 0) return value.roundToLong().toString()
    val factor = 10.0.pow(decimals)
    val scaled = (abs(value) * factor).roundToLong()
    val intPart = scaled / factor.toLong()
    val fracPart = (scaled % factor.toLong()).toString().padStart(decimals, '0')
    val prefix = if (value < 0 && scaled != 0L) "-" else ""
    return "$prefix$intPart.$fracPart"
}

@Preview(
    name = "Mandelbrot Screen",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun MandelbrotScreenPreview() {
    MandelbrotScreen(onBack = {})
}

@Preview(name = "Mandelbrot Top HUD", showBackground = true, backgroundColor = 0xFF05060A, widthDp = 412)
@Composable
private fun MandelbrotTopHudPreview() {
    Box(modifier = Modifier.background(SpaceBackground)) {
        MandelbrotTopHud(
            title = "MANDELBROT",
            badgeText = "1.0×",
            subtitle = "100 ITER · -0.650+0.000i",
            onBackClick = {},
            onResetClick = {},
            onHideHudClick = {},
        )
    }
}

@Preview(name = "Mandelbrot Bottom Dock", showBackground = true, backgroundColor = 0xFF05060A, widthDp = 412)
@Composable
private fun MandelbrotBottomDockPreview() {
    Box(modifier = Modifier.background(SpaceBackground)) {
        MandelbrotBottomDock(
            activeSheet = ControlSheet.NONE,
            selectedSpot = spots.first(),
            selectedPaletteIndex = 0,
            isFlowing = false,
            isJulia = false,
            isOrbit = false,
            hintText = "Pinch · Drag · Double-tap · Tap to hide HUD",
            showGestureHint = true,
            onZoomOut = {},
            onZoomIn = {},
            onToggleSpots = {},
            onToggleJulia = {},
            onToggleOrbit = {},
            onTogglePalettes = {},
            onToggleFlow = {},
            onSelectSpot = {},
            onSelectPalette = {},
        )
    }
}

@Preview(name = "Spots Carousel", showBackground = true, backgroundColor = 0xFF05060A, widthDp = 412)
@Composable
private fun SpotPresetCarouselPreview() {
    Box(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(vertical = 12.dp),
    ) {
        SpotPresetCarousel(
            selectedSpot = spots.first(),
            onSelectSpot = {},
        )
    }
}

@Preview(name = "Palettes Carousel", showBackground = true, backgroundColor = 0xFF05060A, widthDp = 412)
@Composable
private fun PalettePickerCarouselPreview() {
    Box(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(vertical = 12.dp),
    ) {
        PalettePickerCarousel(
            selectedPaletteIndex = 0,
            onSelectPalette = {},
        )
    }
}

