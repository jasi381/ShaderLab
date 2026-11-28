package com.jasmeet.shaderlab.blackhole

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasmeet.shaderlab.shader.AppShader
import com.jasmeet.shaderlab.shader.ShaderCanvas
import com.jasmeet.shaderlab.shader.Shaders
import com.jasmeet.shaderlab.ui.AmberAccent
import com.jasmeet.shaderlab.ui.AmberContainer
import com.jasmeet.shaderlab.ui.DockActionButton
import com.jasmeet.shaderlab.ui.DockPillButton
import com.jasmeet.shaderlab.ui.GlassBorder
import com.jasmeet.shaderlab.ui.GlassSurface
import com.jasmeet.shaderlab.ui.HudIconButton
import com.jasmeet.shaderlab.ui.SpaceBackground
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.ic_back
import shaderlab.shared.generated.resources.ic_explore
import shaderlab.shared.generated.resources.ic_orbit
import shaderlab.shared.generated.resources.ic_pause
import shaderlab.shared.generated.resources.ic_play
import shaderlab.shared.generated.resources.ic_reset
import shaderlab.shared.generated.resources.ic_visibility
import shaderlab.shared.generated.resources.ic_visibility_off
import shaderlab.shared.generated.resources.ic_zoom_in
import shaderlab.shared.generated.resources.ic_zoom_out
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DEFAULT_YAW = 0f
private const val DEFAULT_PITCH = 0.04f
private const val DEFAULT_DIST = 11f
private const val MIN_DIST = 6f
private const val MAX_DIST = 40f

@Composable
fun BlackHoleScreen(
    onBack: () -> Unit = {},
) {
    val shader = remember { AppShader(Shaders.BLACK_HOLE) }
    val scope = rememberCoroutineScope()

    var yaw by remember { mutableFloatStateOf(DEFAULT_YAW) }
    var pitch by remember { mutableFloatStateOf(DEFAULT_PITCH) }
    var dist by remember { mutableFloatStateOf(DEFAULT_DIST) }

    var spin by remember { mutableStateOf(true) }
    var cinematic by remember { mutableStateOf(false) }
    var interacting by remember { mutableStateOf(false) }
    var flying by remember { mutableStateOf(true) }
    var hudVisible by remember { mutableStateOf(true) }
    var hasInteracted by remember { mutableStateOf(false) }
    var introJob by remember { mutableStateOf<Job?>(null) }
    var cameraJob by remember { mutableStateOf<Job?>(null) }

    val fast = interacting || spin || cinematic || flying
    val stepScale = if (fast) 0.09f else 0.05f

    // Fly-in: camera approaches from 40 rs to 11 rs
    LaunchedEffect(Unit) {
        introJob = coroutineContext[Job]
        try {
            animate(
                initialValue = MAX_DIST,
                targetValue = DEFAULT_DIST,
                animationSpec = tween(4000, easing = FastOutSlowInEasing),
            ) { value, _ -> dist = value }
        } finally {
            flying = false
        }
    }

    LaunchedEffect(cinematic) {
        if (!cinematic) return@LaunchedEffect
        val startYaw = yaw
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val t = (now - start) / 1_000_000_000f
                yaw = startYaw + t * 0.12f
                pitch = 0.08f + 0.14f * sin(t * 0.35f)
                dist = DEFAULT_DIST + 1.5f * sin(t * 0.21f)
            }
        }
    }

    fun stopAuto() {
        cinematic = false
        introJob?.cancel()
        cameraJob?.cancel()
    }

    fun smoothZoom(targetDist: Float) {
        stopAuto()
        hasInteracted = true
        val clamped = targetDist.coerceIn(MIN_DIST, MAX_DIST)
        val startDist = dist
        cameraJob = scope.launch {
            animate(
                initialValue = startDist,
                targetValue = clamped,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            ) { value, _ -> dist = value }
        }
    }

    fun resetToInterstellarView() {
        stopAuto()
        hasInteracted = true
        val startYaw = yaw
        val startPitch = pitch
        val startDist = dist
        cameraJob = scope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            ) { t, _ ->
                yaw = startYaw + (DEFAULT_YAW - startYaw) * t
                pitch = startPitch + (DEFAULT_PITCH - startPitch) * t
                dist = startDist + (DEFAULT_DIST - startDist) * t
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBackground),
    ) {
        ShaderCanvas(
            shader = shader,
            animate = spin,
            // raymarch is GPU-bound at full res: render fewer pixels while anything moves
            renderScale = if (fast) 0.4f else 1f,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        interacting = true
                        stopAuto()
                        hasInteracted = true
                        do {
                            val event = awaitPointerEvent()
                        } while (event.changes.any { it.pressed })
                        interacting = false
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        yaw -= pan.x * 0.005f
                        pitch = (pitch + pan.y * 0.005f).coerceIn(-1.4f, 1.4f)
                        dist = (dist / zoom).coerceIn(MIN_DIST, MAX_DIST)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { hudVisible = !hudVisible },
                        onDoubleTap = { smoothZoom(dist * 0.78f) },
                    )
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            if (e.type == PointerEventType.Scroll) {
                                stopAuto()
                                hasInteracted = true
                                val dy = e.changes.first().scrollDelta.y
                                dist = (dist * if (dy < 0) 0.92f else 1.08f).coerceIn(MIN_DIST, MAX_DIST)
                            }
                        }
                    }
                },
        ) {
            setFloat("uAngles", yaw, pitch)
            setFloat("uDist", dist)
            setFloat("uStepScale", stepScale)
        }

        // TOP HUD
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val badgeText = when {
                cinematic -> "CINEMATIC"
                flying -> "APPROACH"
                else -> "${dist.roundToInt()} RS"
            }
            val subtitle = "${dist.roundToInt()} RS · ${if (fast) "FAST" else "HIGH"} QUALITY · ${if (spin) "ACTIVE" else "PAUSED"}"

            BlackHoleTopHud(
                badgeText = badgeText,
                subtitle = subtitle,
                onBackClick = onBack,
                onResetClick = { resetToInterstellarView() },
                onHideHudClick = { hudVisible = false },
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

        // BOTTOM DOCK
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            BlackHoleBottomDock(
                isSpinning = spin,
                isCinematic = cinematic,
                showGestureHint = !hasInteracted,
                onZoomOut = { smoothZoom(dist * 1.28f) },
                onZoomIn = { smoothZoom(dist * 0.78f) },
                onToggleSpin = {
                    hasInteracted = true
                    spin = !spin
                },
                onToggleCinematic = {
                    hasInteracted = true
                    introJob?.cancel()
                    cameraJob?.cancel()
                    cinematic = !cinematic
                },
                onInterstellarView = { resetToInterstellarView() },
            )
        }
    }
}

@Composable
private fun BlackHoleTopHud(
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
                            text = "GARGANTUA",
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
                                .background(AmberAccent),
                        )
                        Text(
                            text = badgeText,
                            color = AmberAccent,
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
private fun BlackHoleBottomDock(
    isSpinning: Boolean,
    isCinematic: Boolean,
    showGestureHint: Boolean,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onToggleSpin: () -> Unit,
    onToggleCinematic: () -> Unit,
    onInterstellarView: () -> Unit,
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
                    text = "Drag to orbit · Pinch · Tap to hide HUD",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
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
                    accentColor = AmberAccent,
                    accentContainer = AmberContainer,
                    onClick = onZoomOut,
                )

                DockActionButton(
                    icon = Res.drawable.ic_zoom_in,
                    contentDescription = "Zoom in",
                    isActive = false,
                    size = 36.dp,
                    accentColor = AmberAccent,
                    accentContainer = AmberContainer,
                    onClick = onZoomIn,
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )

                DockPillButton(
                    icon = if (isSpinning) Res.drawable.ic_pause else Res.drawable.ic_play,
                    label = "Spin",
                    isActive = isSpinning,
                    accentColor = AmberAccent,
                    accentContainer = AmberContainer,
                    onClick = onToggleSpin,
                )

                DockPillButton(
                    icon = Res.drawable.ic_orbit,
                    label = "Cinematic",
                    isActive = isCinematic,
                    accentColor = AmberAccent,
                    accentContainer = AmberContainer,
                    onClick = onToggleCinematic,
                )

                DockPillButton(
                    icon = Res.drawable.ic_explore,
                    label = "Interstellar",
                    isActive = false,
                    accentColor = AmberAccent,
                    accentContainer = AmberContainer,
                    onClick = onInterstellarView,
                )
            }
        }
    }
}

@Preview(
    name = "Black Hole Screen",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun BlackHoleScreenPreview() {
    BlackHoleScreen(onBack = {})
}

@Preview(name = "Black Hole Top HUD", showBackground = true, backgroundColor = 0xFF05060A, widthDp = 412)
@Composable
private fun BlackHoleTopHudPreview() {
    Box(modifier = Modifier.background(SpaceBackground)) {
        BlackHoleTopHud(
            badgeText = "11 RS",
            subtitle = "11 RS · FAST QUALITY · ACTIVE",
            onBackClick = {},
            onResetClick = {},
            onHideHudClick = {},
        )
    }
}

@Preview(name = "Black Hole Bottom Dock", showBackground = true, backgroundColor = 0xFF05060A, widthDp = 412)
@Composable
private fun BlackHoleBottomDockPreview() {
    Box(modifier = Modifier.background(SpaceBackground)) {
        BlackHoleBottomDock(
            isSpinning = true,
            isCinematic = false,
            showGestureHint = true,
            onZoomOut = {},
            onZoomIn = {},
            onToggleSpin = {},
            onToggleCinematic = {},
            onInterstellarView = {},
        )
    }
}
