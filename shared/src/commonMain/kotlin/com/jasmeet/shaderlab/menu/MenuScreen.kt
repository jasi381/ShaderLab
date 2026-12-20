package com.jasmeet.shaderlab.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasmeet.shaderlab.navigation.ShaderRoute
import com.jasmeet.shaderlab.shader.AppShader
import com.jasmeet.shaderlab.shader.ShaderCanvas
import com.jasmeet.shaderlab.snowglobe.GlobeTheme
import com.jasmeet.shaderlab.snowglobe.rememberGreetingImage
import com.jasmeet.shaderlab.snowglobe.opensIn
import com.jasmeet.shaderlab.snowglobe.themeToday
import com.jasmeet.shaderlab.snowglobe.today
import com.jasmeet.shaderlab.ui.SpaceBackground
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.bricolage_bold
import shaderlab.shared.generated.resources.bricolage_regular
import shaderlab.shared.generated.resources.ic_arrow_forward
import kotlin.math.abs

private val Worlds = World.entries
private val LensSize = 54.dp
private val Opening = CubicBezierEasing(0.6f, 0f, 0.15f, 1f)

/**
 * The menu is the experiments themselves: one fills the screen, live, and the others wait in small glass lenses.
 * Swiping, or picking a lens, crosses over to that one; each has its own way in and out (Crossing.kt).
 */
@Composable
fun MenuScreen(onOpen: (ShaderRoute) -> Unit) {
    val haptics = LocalHapticFeedback.current

    fun open(world: World) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress) // the firm one
        onOpen(world.route)
    }

    // starts on the newest one; coming back from an experiment lands on the same one
    var current by rememberSaveable { mutableStateOf(World.SNOW_GLOBE) }
    var next by remember { mutableStateOf<World?>(null) }
    val growth = remember { Animatable(0f) } // of the next world: 1 is the whole screen
    val scope = rememberCoroutineScope()
    val lenses = remember { mutableStateMapOf<World, Rect>() }

    val globe = remember { themeToday() }
    val newYear = globe == GlobeTheme.NEW_YEAR
    val sealed = remember { globe.opensIn() > 0 }
    val (_, month, day) = globe.opens
    val opensOn = "$day ${if (month == 12) "December" else "January"}"
    val greeting = rememberGreetingImage(
        when {
            sealed -> opensOn
            newYear -> remember { today() }.let { (year, month) -> "Happy New Year ${if (month == 1) year else year + 1}" }
            else -> "Merry Christmas"
        },
        if (newYear) 160f else 190f,
    )

    // made up front: compiling one in the middle of a crossing makes it stutter
    val shaders = remember { Worlds.associateWith { it.shader(newYear, sealed) } }

    // cut short by the next swipe, a lens that was already opening counts as open
    suspend fun settle() {
        next?.let { if (growth.targetValue == 1f) current = it }
        next = null
        growth.snapTo(0f)
    }

    suspend fun finish(open: Boolean) {
        if (open) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        growth.animateTo(if (open) 1f else 0f, tween((if (open) 850 else 350) - (300 * growth.value).toInt(), easing = Opening))
        if (open) next?.let { current = it }
        next = null
        growth.snapTo(0f)
    }

    fun go(to: World) {
        scope.launch {
            settle()
            if (to == current) return@launch
            next = to
            finish(open = true)
        }
    }

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() } // for the arrow keys

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBackground)
            .onKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (it.key) {
                    Key.DirectionRight, Key.DirectionLeft -> {
                        focus.requestFocus() // off a lens clicked earlier, which would take the next Enter
                        go(current.step(if (it.key == Key.DirectionRight) 1 else -1))
                    }
                    Key.Enter -> open(current)
                    else -> return@onKeyEvent false
                }
                true
            }
            .focusRequester(focus)
            .focusable()
            .pointerInput(Unit) {
                var pulled = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        pulled = 0f
                        scope.launch { settle() }
                    },
                    onDragEnd = { scope.launch { if (next != null) finish(open = growth.value > 0.16f) } },
                    onDragCancel = { scope.launch { finish(open = false) } },
                ) { _, dx ->
                    pulled += dx
                    scope.launch {
                        next = current.step(if (pulled < 0) 1 else -1)
                        growth.snapTo((abs(pulled) / (size.width * 0.9f)).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                // a mouse wheel steps through them, one per flick
                awaitPointerEventScope {
                    var last = 0L
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.first()
                        if (event.type != PointerEventType.Scroll || change.uptimeMillis - last < 700) continue
                        val by = change.scrollDelta.x + change.scrollDelta.y
                        if (by == 0f) continue
                        last = change.uptimeMillis
                        go(current.step(if (by > 0) 1 else -1))
                    }
                }
            }
            .pointerInput(Unit) { detectTapGestures { if (next == null) open(current) } },
    ) {
        val wide = maxWidth >= 700.dp

        for (world in listOfNotNull(current, next)) key(world) {
            val entering = world == next
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    clip = next != null
                    if (clip) shape = Cut(world, entering, growth.value, lenses[world] ?: Rect.Zero)
                },
            ) {
                LiveWorld(
                    world, shaders.getValue(world), greeting,
                    Modifier.fillMaxSize().graphicsLayer { if (next != null) move(world, entering, growth.value) }
                        .lifted(if (wide) 0f else world.lift),
                    live = entering || next == null, // the one leaving holds still: two of these at once is a lot of GPU
                )
            }
        }

        next?.let { world ->
            Canvas(Modifier.fillMaxSize()) {
                val rim = world.entry(growth.value, lenses[world] ?: Rect.Zero, size)
                val fade = 1 - growth.value
                drawPath(rim, world.accent, alpha = 0.3f * fade, style = Stroke(20.dp.toPx()))
                drawPath(rim, Color.White, alpha = 0.9f * fade, style = Stroke(2.dp.toPx()))
            }
        }

        Spacer(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.35f),
                    0.16f to Color.Transparent,
                    0.48f to Color.Transparent,
                    0.74f to Color.Black.copy(alpha = 0.62f),
                    1f to Color.Black.copy(alpha = 0.88f),
                ),
            ),
        )

        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = if (wide) 48.dp else 24.dp, vertical = if (wide) 36.dp else 20.dp)) {
            val about: @Composable () -> Unit = {
                // both texts share one place, and cross over as the lens grows
                Box(contentAlignment = Alignment.BottomStart) {
                    for (world in listOfNotNull(current, next)) key(world) {
                        About(
                            world, wide, opensOn.takeIf { sealed && world == World.SNOW_GLOBE }, onOpen = { open(world) },
                            Modifier.graphicsLayer {
                                val p = growth.value
                                alpha = if (world == next) (p * 2.2f - 1.2f).coerceAtLeast(0f) else (1 - p * 2.6f).coerceAtLeast(0f)
                                translationY = (if (world == next) 1 - p else -p) * 36.dp.toPx()
                            },
                        )
                    }
                }
            }
            val picker: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(if (wide) 18.dp else 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (world in Worlds) LensButton(
                        world, remember { world.shader(newYear, sealed) }, greeting,
                        chosen = { if (world == next) growth.value else if (world == current) 1 - growth.value else 0f },
                        selected = world == (next ?: current),
                        onClick = { go(world) },
                        modifier = Modifier.onGloballyPositioned { lenses[world] = it.boundsInRoot() },
                    )
                }
            }

            if (wide) {
                Row(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    about()
                    picker()
                }
            } else {
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth()) { about() }
                    Spacer(Modifier.height(30.dp))
                    picker()
                }
            }
        }
    }
}

/** Taller than the screen and hung from its bottom edge, so the middle moves up and nothing is left empty. */
private fun Modifier.lifted(part: Float) = layout { measurable, constraints ->
    val extra = (constraints.maxHeight * part * 2).toInt()
    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, constraints.maxHeight + extra))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, -extra) }
}

@Composable
private fun bricolage() = FontFamily(Font(Res.font.bricolage_regular), Font(Res.font.bricolage_bold, FontWeight.Bold))

private fun World.step(by: Int) = Worlds[(ordinal + by + Worlds.size) % Worlds.size]

@Composable
private fun LiveWorld(
    world: World,
    shader: AppShader,
    greeting: ImageBitmap,
    modifier: Modifier,
    live: Boolean,
    renderScale: Float = 0.45f,
) {
    var time by remember { mutableFloatStateOf(0f) }
    ShaderCanvas(
        shader = shader,
        modifier = modifier,
        animate = live,
        renderScale = renderScale,
        onFrame = { time = it },
    ) { world.pose(this, time, greeting) }
}

@Composable
private fun About(world: World, wide: Boolean, sealedUntil: String?, onOpen: () -> Unit, modifier: Modifier) {
    Column(modifier) {
        Text(
            world.title,
            color = Color.White,
            style = world.lettering,
            fontFamily = FontFamily(Font(world.font)),
            fontSize = ((if (wide) 78 else 54) * world.size).sp,
            modifier = Modifier.semantics {
                heading()
                contentDescription = world.spokenTitle
            },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (sealedUntil != null) "Something is in there. The storm clears on $sealedUntil." else world.line,
            color = Color.White.copy(alpha = 0.86f),
            fontSize = if (wide) 18.sp else 16.sp,
            lineHeight = if (wide) 26.sp else 23.sp,
            fontFamily = bricolage(),
            modifier = Modifier.widthIn(max = if (wide) 320.dp else 280.dp), // leaves no word alone on the last line
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(world.accent.copy(alpha = 0.22f))
                .border(1.dp, world.accent.copy(alpha = 0.6f), RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onOpen)
                .heightIn(min = 48.dp)
                .padding(start = 22.dp, end = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (sealedUntil != null) "Take a peek" else world.action, color = Color.White, fontSize = 16.sp, fontFamily = bricolage(), fontWeight = FontWeight.Bold)
            Icon(painterResource(Res.drawable.ic_arrow_forward), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

/** A still of the world behind glass. [chosen] goes from 0 to 1 as it becomes the one on screen. */
@Composable
private fun LensButton(
    world: World,
    shader: AppShader,
    greeting: ImageBitmap,
    chosen: () -> Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier = modifier
            .size(LensSize)
            .drawBehind {
                drawCircle(world.accent, size.width / 2 + 5.dp.toPx(), alpha = chosen(), style = Stroke(2.dp.toPx()))
            }
            .clip(CircleShape)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { contentDescription = world.spokenTitle },
    ) {
        LiveWorld(world, shader, greeting, Modifier.fillMaxSize(), live = false, renderScale = 1f)
        Canvas(Modifier.fillMaxSize()) {
            // the glass: darker toward the rim, with light caught at the top left
            drawCircle(Brush.radialGradient(0.62f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f)))
            drawArc(Color.White, 190f, 70f, useCenter = false, Offset(size.width * 0.09f, size.height * 0.09f), size * 0.82f, alpha = 0.75f, style = Stroke(1.6.dp.toPx()))
            drawCircle(Color.White, size.width / 2 - 0.5.dp.toPx(), alpha = 0.4f, style = Stroke(1.dp.toPx()))
        }
    }
}

@Preview(name = "Menu", widthDp = 390, heightDp = 844)
@Composable
private fun MenuPreview() = MenuScreen(onOpen = {})

@Preview(name = "Menu wide", widthDp = 1100, heightDp = 760)
@Composable
private fun MenuWidePreview() = MenuScreen(onOpen = {})
