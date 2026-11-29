package com.jasmeet.shaderlab.ocean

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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.jasmeet.shaderlab.ui.DockActionButton
import com.jasmeet.shaderlab.ui.DockPillButton
import com.jasmeet.shaderlab.ui.GlassBorder
import com.jasmeet.shaderlab.ui.GlassSurface
import com.jasmeet.shaderlab.ui.HudIconButton
import com.jasmeet.shaderlab.ui.SpaceBackground
import com.jasmeet.shaderlab.ui.SunsetAccent
import com.jasmeet.shaderlab.ui.SunsetContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.ic_back
import shaderlab.shared.generated.resources.ic_pause
import shaderlab.shared.generated.resources.ic_play
import shaderlab.shared.generated.resources.ic_reset
import shaderlab.shared.generated.resources.ic_sun
import shaderlab.shared.generated.resources.ic_visibility
import shaderlab.shared.generated.resources.ic_visibility_off
import shaderlab.shared.generated.resources.ic_waves
import kotlin.math.abs
import kotlin.math.roundToInt

// sun elevation in radians
private const val SUN_SUNSET = 0.04f
private const val SUN_DAY = 0.5f // high enough for daylight, low enough to stay in frame
private const val SUN_NIGHT = -0.09f
private const val SUN_MIN = -0.15f
private const val SUN_MAX = 1.2f

private const val SEA_CALM = 1f
private const val SEA_STORM = 1.8f
private const val CAMERA_PITCH = -0.1f

@Composable
fun OceanScreen(
    onBack: () -> Unit = {},
) {
    val shader = remember { AppShader(Shaders.OCEAN) }
    val scope = rememberCoroutineScope()

    var yaw by remember { mutableFloatStateOf(0f) }
    var sun by remember { mutableFloatStateOf(SUN_SUNSET) }
    var sea by remember { mutableFloatStateOf(SEA_CALM) }
    var playing by remember { mutableStateOf(true) }
    var interacting by remember { mutableStateOf(false) }
    var hudVisible by remember { mutableStateOf(true) }
    var hasInteracted by remember { mutableStateOf(false) }
    var sunJob by remember { mutableStateOf<Job?>(null) }
    var seaJob by remember { mutableStateOf<Job?>(null) }

    fun animateSun(target: Float) {
        hasInteracted = true
        sunJob?.cancel()
        val start = sun
        sunJob = scope.launch {
            animate(start, target, animationSpec = tween(1400, easing = FastOutSlowInEasing)) { v, _ -> sun = v }
        }
    }

    fun toggleStorm() {
        hasInteracted = true
        seaJob?.cancel()
        val start = sea
        val target = if (sea > (SEA_CALM + SEA_STORM) / 2) SEA_CALM else SEA_STORM
        seaJob = scope.launch {
            animate(start, target, animationSpec = tween(1800, easing = FastOutSlowInEasing)) { v, _ -> sea = v }
        }
    }

    fun reset() {
        animateSun(SUN_SUNSET)
        val startYaw = yaw
        scope.launch {
            animate(startYaw, 0f, animationSpec = tween(900, easing = FastOutSlowInEasing)) { v, _ -> yaw = v }
        }
        if (sea != SEA_CALM) toggleStorm()
    }

    val fast = playing || interacting

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBackground),
    ) {
        ShaderCanvas(
            shader = shader,
            animate = playing,
            // waves are raymarched per pixel: render fewer pixels while the sea moves
            renderScale = if (fast) 0.35f else 1f,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        interacting = true
                        hasInteracted = true
                        do {
                            val event = awaitPointerEvent()
                        } while (event.changes.any { it.pressed })
                        interacting = false
                    }
                }
                .pointerInput(Unit) {
                    // sideways looks around, up/down moves the sun
                    detectDragGestures { _, drag ->
                        sunJob?.cancel()
                        yaw += drag.x * 0.004f
                        sun = (sun - drag.y * 0.0007f).coerceIn(SUN_MIN, SUN_MAX)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { hudVisible = !hudVisible })
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            if (e.type == PointerEventType.Scroll) {
                                sunJob?.cancel()
                                hasInteracted = true
                                val dy = e.changes.first().scrollDelta.y
                                sun = (sun - dy * 0.03f).coerceIn(SUN_MIN, SUN_MAX)
                            }
                        }
                    }
                },
        ) {
            setFloat("uLook", yaw, CAMERA_PITCH)
            setFloat("uSun", sun)
            setFloat("uSea", sea)
        }

        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val degrees = (sun * 57.2958f).roundToInt()
            OceanTopHud(
                badgeText = timeOfDayLabel(sun),
                subtitle = "SUN ${degrees}° · ${if (sea > 1.4f) "STORM" else "CALM"} · ${if (playing) "LIVE" else "PAUSED"}",
                onBackClick = onBack,
                onResetClick = { reset() },
                onHideHudClick = { hudVisible = false },
            )
        }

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

        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            OceanBottomDock(
                sun = sun,
                isPlaying = playing,
                isStorm = sea > (SEA_CALM + SEA_STORM) / 2,
                showGestureHint = !hasInteracted,
                onTogglePlay = {
                    hasInteracted = true
                    playing = !playing
                },
                onSunset = { animateSun(SUN_SUNSET) },
                onDay = { animateSun(SUN_DAY) },
                onNight = { animateSun(SUN_NIGHT) },
                onToggleStorm = { toggleStorm() },
            )
        }
    }
}

private fun timeOfDayLabel(sun: Float): String = when {
    sun < -0.02f -> "NIGHT"
    sun < 0.18f -> "SUNSET"
    sun < 0.5f -> "GOLDEN HOUR"
    else -> "DAY"
}

@Composable
private fun OceanTopHud(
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
                            text = "OCEAN",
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
                                .background(SunsetAccent),
                        )
                        Text(
                            text = badgeText,
                            color = SunsetAccent,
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
private fun OceanBottomDock(
    sun: Float,
    isPlaying: Boolean,
    isStorm: Boolean,
    showGestureHint: Boolean,
    onTogglePlay: () -> Unit,
    onSunset: () -> Unit,
    onDay: () -> Unit,
    onNight: () -> Unit,
    onToggleStorm: () -> Unit,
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
                    text = "Drag sideways to look · Up/down moves the sun",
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
                    icon = if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play,
                    contentDescription = if (isPlaying) "Pause waves" else "Play waves",
                    isActive = false,
                    size = 36.dp,
                    accentColor = SunsetAccent,
                    accentContainer = SunsetContainer,
                    onClick = onTogglePlay,
                )

                DockActionButton(
                    icon = Res.drawable.ic_waves,
                    contentDescription = if (isStorm) "Calm the sea" else "Storm",
                    isActive = isStorm,
                    size = 36.dp,
                    accentColor = SunsetAccent,
                    accentContainer = SunsetContainer,
                    onClick = onToggleStorm,
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )

                DockPillButton(
                    icon = Res.drawable.ic_sun,
                    label = "Sunset",
                    isActive = abs(sun - SUN_SUNSET) < 0.02f,
                    accentColor = SunsetAccent,
                    accentContainer = SunsetContainer,
                    onClick = onSunset,
                )

                DockPillButton(
                    icon = Res.drawable.ic_sun,
                    label = "Day",
                    isActive = abs(sun - SUN_DAY) < 0.02f,
                    accentColor = SunsetAccent,
                    accentContainer = SunsetContainer,
                    onClick = onDay,
                )

                DockPillButton(
                    icon = Res.drawable.ic_sun,
                    label = "Night",
                    isActive = abs(sun - SUN_NIGHT) < 0.02f,
                    accentColor = SunsetAccent,
                    accentContainer = SunsetContainer,
                    onClick = onNight,
                )
            }
        }
    }
}

@Preview(
    name = "Ocean Screen",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun OceanScreenPreview() {
    OceanScreen(onBack = {})
}
