package com.jasmeet.shaderlab.snowglobe

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.jasmeet.shaderlab.shader.AppShader
import com.jasmeet.shaderlab.shader.ShaderCanvas
import com.jasmeet.shaderlab.shader.Shaders
import com.jasmeet.shaderlab.shader.snapshot
import com.jasmeet.shaderlab.ui.DockActionButton
import com.jasmeet.shaderlab.ui.DockPillButton
import com.jasmeet.shaderlab.ui.FestiveAccent
import com.jasmeet.shaderlab.ui.FestiveContainer
import com.jasmeet.shaderlab.ui.GlassBorder
import com.jasmeet.shaderlab.ui.GlassSurface
import com.jasmeet.shaderlab.ui.HudIconButton
import com.jasmeet.shaderlab.ui.SpaceBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.ic_back
import shaderlab.shared.generated.resources.ic_calendar
import shaderlab.shared.generated.resources.ic_pause
import shaderlab.shared.generated.resources.ic_play
import shaderlab.shared.generated.resources.ic_reset
import shaderlab.shared.generated.resources.ic_share
import shaderlab.shared.generated.resources.ic_snowflake
import shaderlab.shared.generated.resources.ic_sound_off
import shaderlab.shared.generated.resources.ic_sound_on
import shaderlab.shared.generated.resources.ic_sparkle
import shaderlab.shared.generated.resources.ic_tree
import shaderlab.shared.generated.resources.ic_visibility
import shaderlab.shared.generated.resources.ic_visibility_off

/** What the postcard is doing: lining up the photo, on screen, or flying off. */
private enum class CardStage { NONE, AIMING, SHOWN, LEAVING }

/** [opens] is the (year, month, day) it stops being a secret. */
internal enum class GlobeTheme(val opens: Triple<Int, Int, Int>) {
    CHRISTMAS(Triple(2026, 12, 25)),
    NEW_YEAR(Triple(2027, 1, 1)),
}

private val MONTHS = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")

/** New Year shows from 27 Dec to 6 Jan; every other day is Christmas. */
internal fun themeFor(month: Int, day: Int): GlobeTheme =
    if ((month == 12 && day >= 27) || (month == 1 && day <= 6)) GlobeTheme.NEW_YEAR else GlobeTheme.CHRISTMAS

@Composable
fun SnowGlobeScreen(
    onBack: () -> Unit = {},
) {
    val xmasShader = remember { AppShader(Shaders.SNOW_GLOBE_XMAS) }
    val newYearShader = remember { AppShader(Shaders.SNOW_GLOBE_NEW_YEAR) }
    val scope = rememberCoroutineScope()

    val date = remember { today() }
    val (year, month, day) = date
    val autoTheme = remember { themeToday() }
    // the New Year that's coming (or the one that just started, in early January)
    val newYear = if (month == 1) year else year + 1

    var theme by remember { mutableStateOf(autoTheme) }
    var chosenByUser by remember { mutableStateOf(false) }
    var opensIn by remember(theme) { mutableLongStateOf(theme.opensIn()) }
    val sealed = opensIn > 0
    val seal = remember { Animatable(1f) } // the blizzard in the glass; it also clears when an open globe is picked up
    var yaw by remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(true) }
    var interacting by remember { mutableStateOf(false) }
    var hudVisible by remember { mutableStateOf(true) }
    var hasInteracted by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    var shaking by remember { mutableStateOf(false) }
    val rumble = rememberRumble()
    var card by remember { mutableStateOf(CardStage.NONE) }
    var sender by rememberSaveable { mutableStateOf("") } // kept for the next card
    val still = card == CardStage.AIMING || card == CardStage.SHOWN
    val haptics = LocalHapticFeedback.current
    val photoLayer = rememberGraphicsLayer()

    // everything Canvas draws around the globe; it works in dp
    val air = remember { GlobeAir() }
    val density = LocalDensity.current.density
    var screen by remember { mutableStateOf(IntSize.Zero) }
    var topHudHeight by remember { mutableIntStateOf(0) }
    var dock by remember { mutableStateOf(Rect.Zero) }

    // off at first: browsers block sound until a tap, and nobody likes surprise music
    var soundOn by remember { mutableStateOf(false) }
    val xmasSong by rememberSound("files/globe_christmas.mp3", loop = true)
    val newYearSong by rememberSound("files/globe_new_year.mp3", loop = true)
    val shutter by rememberSound("files/shutter.mp3", loop = false)

    // phones are really shaken; everything else taps the globe
    val motion = rememberMotionSensor()

    fun shakeGlobe(strength: Float = 1f) {
        hasInteracted = true
        rumble(strength)
        air.shake(strength)
        scope.launch {
            shaking = true
            shake.snapTo(max(shake.value, 0.5f + 0.5f * strength))
            shake.animateTo(0f, tween(2400, easing = LinearOutSlowInEasing))
            shaking = false
        }
    }

    // switching themes stirs up the snow, which hides the swap between the two shaders
    fun selectTheme(target: GlobeTheme, byUser: Boolean) {
        chosenByUser = byUser
        if (target != theme) {
            theme = target
            air.setTheme(target == GlobeTheme.NEW_YEAR)
            shakeGlobe()
        }
    }

    if (motion != null) DeviceShakeEffect(motion, enabled = playing && !still) { shakeGlobe(it) }

    fun reset() {
        selectTheme(autoTheme, byUser = false)
        val start = yaw
        scope.launch {
            animate(start, 0f, animationSpec = tween(900, easing = FastOutSlowInEasing)) { v, _ -> yaw = v }
        }
    }

    val isNewYear = theme == GlobeTheme.NEW_YEAR
    val song = if (isNewYear) newYearSong else xmasSong
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val opensOn = "${theme.opens.third} ${MONTHS[theme.opens.second - 1]}"
    val songPlaying = soundOn && playing && !still && lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    // pausing keeps the place in the song; switching themes starts the next one from the top
    DisposableEffect(song) {
        onDispose { song?.stop() }
    }
    DisposableEffect(song, songPlaying) {
        if (songPlaying) song?.play()
        onDispose { song?.pause() }
    }

    val greeting = remember(isNewYear, newYear, opensIn.coerceAtLeast(0)) {
        if (sealed) countdown(opensIn) else if (isNewYear) "Happy New Year $newYear" else "Merry Christmas"
    }
    val greetingImage = rememberGreetingImage(greeting, if (isNewYear) 160f else 190f)

    LaunchedEffect(theme) {
        while (opensIn > 0) {
            delay(200)
            opensIn = theme.opensIn()
            if (opensIn <= 0) shakeGlobe() // midnight, and they are watching
        }
    }
    LaunchedEffect(theme, sealed) {
        air.sealed = sealed
        if (sealed) seal.snapTo(1f) else seal.animateTo(0f, tween(4500, easing = LinearEasing))
    }
    LaunchedEffect(Unit) { air.setTheme(isNewYear) }
    LaunchedEffect(screen, density) {
        if (screen == IntSize.Zero) return@LaunchedEffect
        air.resize(screen.width / density, screen.height / density)
        // a desktop window is still being dragged: wait for its final size before drawing new frost
        delay(120)
        air.frost.prepare(screen.width / density, screen.height / density)
    }
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    LaunchedEffect(hudVisible, topHudHeight, statusBar, density) {
        air.lights.hangFrom = (if (hudVisible) topHudHeight else statusBar) / density
    }
    LaunchedEffect(hudVisible, dock, density) {
        if (hudVisible) {
            air.snow.setDock(Rect(dock.left / density, dock.top / density, dock.right / density, dock.bottom / density), isNewYear)
        } else {
            air.snow.drop()
        }
    }

    val blur by animateDpAsState(if (card == CardStage.SHOWN) 16.dp else 0.dp, tween(350))
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBackground)
            .blur(blur)
            .onSizeChanged { screen = it },
    ) {
        ShaderCanvas(
            shader = if (isNewYear) newYearShader else xmasShader,
            animate = playing && !still,
            onFrame = air::advance,
            // the globe ray marches a whole scene per pixel: render fewer pixels while it animates
            renderScale = if (playing || interacting) 0.45f else 1f,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(density) {
                    awaitEachGesture {
                        var last = awaitFirstDown(requireUnconsumed = false).position / density
                        air.touch(last, last)
                        interacting = true
                        hasInteracted = true
                        do {
                            val event = awaitPointerEvent()
                            val now = event.changes.first().position / density
                            air.touch(last, now)
                            last = now
                        } while (event.changes.any { it.pressed })
                        interacting = false
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dx -> yaw -= dx * 0.006f }
                }
                .then(if (motion != null) Modifier else Modifier.pointerInput(Unit) { detectTapGestures { shakeGlobe() } }),
        ) {
            setImage("uText", greetingImage)
            setFloat("uYaw", yaw)
            setFloat("uShake", shake.value)
            setFloat("uTextOn", 1f)
            setFloat("uOut", if (air.santaOutside) 1f else 0f)
            setFloat("uHide", seal.value * (1 - 0.42f * shake.value)) // a shake gives a glimpse
        }

        if (!isNewYear) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                scale(density, density, Offset.Zero) { air.frost.draw(this, air.view) }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            air.frame
            air.view.yaw = yaw
            scale(density, density, Offset.Zero) { air.drawFar(this) }
        }

        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { if (hudVisible) topHudHeight = it.height },
        ) {
            SnowGlobeTopHud(
                badgeText = if (isNewYear) "NEW YEAR" else "CHRISTMAS",
                subtitle = (if (sealed) "OPENS $opensOn" else if (chosenByUser) "CHOSEN BY YOU" else "AUTO · $day ${MONTHS[month - 1]}") +
                    " · " + (if (playing) "LIVE" else "PAUSED"),
                onBackClick = onBack,
                soundOn = soundOn,
                onSoundClick = {
                    soundOn = !soundOn
                    // Safari only allows play() inside the tap itself, not in the effect a frame later
                    if (soundOn && playing) song?.play()
                },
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
            SnowGlobeBottomDock(
                theme = theme,
                chosenByUser = chosenByUser,
                isShaking = shaking,
                isPlaying = playing,
                showGestureHint = sealed || !hasInteracted,
                onTogglePlay = {
                    hasInteracted = true
                    playing = !playing
                },
                onShake = { shakeGlobe() },
                onChristmas = { selectTheme(GlobeTheme.CHRISTMAS, byUser = true) },
                onNewYear = { selectTheme(GlobeTheme.NEW_YEAR, byUser = true) },
                onToday = { selectTheme(autoTheme, byUser = false) },
                gestureHint = if (sealed) {
                    "Opens $opensOn at midnight · " + (if (motion != null) "Shake your phone to peek" else "Tap to peek")
                } else if (motion != null) "Drag to turn · Shake your phone" else "Drag to turn · Tap to shake",
                onShare = if (seal.value > 0) null else {
                    {
                        hasInteracted = true
                        card = CardStage.AIMING
                    }
                },
                onDockPlaced = { dock = it },
                onDockPressed = { air.snow.knock(it / density) },
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            air.frame
            scale(density, density, Offset.Zero) { air.drawNear(this) }
        }
    }

    if (card != CardStage.NONE) {
        PostcardDialog(
            newYear = isNewYear,
            greeting = greeting,
            postmark = "$day ${MONTHS[month - 1]}" to "$year",
            view = air.view,
            sender = sender,
            onSenderChange = { sender = it },
            takePhoto = {
                (if (isNewYear) newYearShader else xmasShader).run {
                    setImage("uText", greetingImage)
                    setFloat("uTime", air.view.time)
                    setFloat("uYaw", yaw)
                    setFloat("uShake", shake.value)
                    setFloat("uTextOn", 1f)
                    setFloat("uOut", 0f)
                    setFloat("uHide", 0f)
                    snapshot(photoLayer, PHOTO_W, PHOTO_H)
                }
            },
            onShutter = {
                card = CardStage.SHOWN
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                // even with the sound off: that button is for the music, and a photo without a click feels broken
                shutter?.stop()
                shutter?.play()
            },
            onLeaving = { card = CardStage.LEAVING },
            onClose = { card = CardStage.NONE },
        )
    }
}

@Composable
private fun SnowGlobeTopHud(
    badgeText: String,
    subtitle: String,
    soundOn: Boolean,
    onBackClick: () -> Unit,
    onSoundClick: () -> Unit,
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
                            text = "GLOBE",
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
                                .background(FestiveAccent),
                        )
                        Text(
                            text = badgeText,
                            color = FestiveAccent,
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
                icon = if (soundOn) Res.drawable.ic_sound_on else Res.drawable.ic_sound_off,
                contentDescription = if (soundOn) "Turn sound off" else "Turn sound on",
                onClick = onSoundClick,
            )
            HudIconButton(
                icon = Res.drawable.ic_reset,
                contentDescription = "Reset view and theme",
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
private fun SnowGlobeBottomDock(
    theme: GlobeTheme,
    chosenByUser: Boolean,
    isShaking: Boolean,
    isPlaying: Boolean,
    showGestureHint: Boolean,
    onTogglePlay: () -> Unit,
    onShake: () -> Unit,
    onChristmas: () -> Unit,
    onNewYear: () -> Unit,
    onToday: () -> Unit,
    gestureHint: String,
    onShare: (() -> Unit)?, // null while there is nothing to photograph yet
    onDockPlaced: (Rect) -> Unit,
    onDockPressed: (x: Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HintAndShare(gestureHint, showGestureHint, onShare)

        Surface(
            shape = RoundedCornerShape(30.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .onGloballyPositioned { onDockPlaced(it.boundsInRoot()) }
                .pointerInput(Unit) {
                    // only watches: the buttons still get the press
                    awaitEachGesture {
                        onDockPressed(awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).position.x)
                    }
                },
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
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    isActive = false,
                    size = 36.dp,
                    accentColor = FestiveAccent,
                    accentContainer = FestiveContainer,
                    onClick = onTogglePlay,
                )

                DockActionButton(
                    icon = Res.drawable.ic_calendar,
                    contentDescription = "Use today's date",
                    isActive = !chosenByUser,
                    size = 36.dp,
                    accentColor = FestiveAccent,
                    accentContainer = FestiveContainer,
                    onClick = onToday,
                )

                DockActionButton(
                    icon = Res.drawable.ic_snowflake,
                    contentDescription = "Shake the globe",
                    isActive = isShaking,
                    size = 36.dp,
                    accentColor = FestiveAccent,
                    accentContainer = FestiveContainer,
                    onClick = onShake,
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )

                DockPillButton(
                    icon = Res.drawable.ic_tree,
                    label = "Christmas",
                    isActive = theme == GlobeTheme.CHRISTMAS,
                    accentColor = FestiveAccent,
                    accentContainer = FestiveContainer,
                    onClick = onChristmas,
                )

                DockPillButton(
                    icon = Res.drawable.ic_sparkle,
                    label = "New Year",
                    isActive = theme == GlobeTheme.NEW_YEAR,
                    accentColor = FestiveAccent,
                    accentContainer = FestiveContainer,
                    onClick = onNewYear,
                )
            }
        }
    }
}

@Composable
private fun HintAndShare(gestureHint: String, showGestureHint: Boolean, onShare: (() -> Unit)?) {
    Box(
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(bottom = 12.dp),
        contentAlignment = Alignment.Center,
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
            ) {
                Text(
                    text = gestureHint,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        if (onShare != null) Box(Modifier.align(Alignment.CenterEnd)) {
            HudIconButton(
                icon = Res.drawable.ic_share,
                contentDescription = "Share a postcard",
                size = 44.dp,
                onClick = onShare,
            )
        }
    }
}

@Preview(
    name = "Snow Globe Screen",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun SnowGlobeScreenPreview() {
    SnowGlobeScreen(onBack = {})
}
