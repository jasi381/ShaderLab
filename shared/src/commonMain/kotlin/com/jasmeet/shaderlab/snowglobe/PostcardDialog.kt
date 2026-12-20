package com.jasmeet.shaderlab.snowglobe

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.jasmeet.shaderlab.ui.DockPillButton
import com.jasmeet.shaderlab.ui.FestiveAccent
import com.jasmeet.shaderlab.ui.FestiveContainer
import com.jasmeet.shaderlab.ui.GlassBorder
import com.jasmeet.shaderlab.ui.GlassSurface
import com.jasmeet.shaderlab.ui.HudIconButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.Font
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.great_vibes
import shaderlab.shared.generated.resources.ic_close
import shaderlab.shared.generated.resources.ic_quote
import shaderlab.shared.generated.resources.ic_share

private const val MAX_NAME = 24

/** A dialog that covers the whole window, sees the keyboard's insets, and leaves dimming and animation to [content]. */
@Composable
internal expect fun FullScreenDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit)

/**
 * Takes a picture of the globe, which turns into a card floating over it. The names are written right on the paper.
 * [takePhoto] renders the globe once, as it looked when Share was pressed. [onShutter] is called at
 * the moment of the flash, [onLeaving] when the card starts to fly off, and [onClose] when it is gone.
 */
@Composable
internal fun PostcardDialog(
    newYear: Boolean,
    greeting: String,
    postmark: Pair<String, String>,
    view: GlobeView,
    sender: String,
    onSenderChange: (String) -> Unit,
    takePhoto: suspend () -> ImageBitmap,
    onShutter: () -> Unit,
    onLeaving: () -> Unit,
    onClose: () -> Unit,
) {
    var to by remember { mutableStateOf("") }
    // kept here as well: a round trip through the screen below drops letters when typing fast
    var from by remember { mutableStateOf(sender) }
    val quotes = if (newYear) NewYearQuotes else ChristmasQuotes
    var quoteIndex by remember { mutableIntStateOf(quotes.indices.random()) }
    val quote = quotes[quoteIndex]

    // the viewfinder closes in on the globe, the flash goes off, and what was on the screen is a photo
    // in the same place, which then shrinks and settles a little crooked, like a card put down on a table
    var photo by remember { mutableStateOf<ImageBitmap?>(null) }
    val aim = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    val arrival = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        aim.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 260f))
        photo = try {
            takePhoto()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("Could not take the photo: $e")
            onClose()
            return@LaunchedEffect
        }
        flash.snapTo(1f)
        onShutter()
        launch { flash.animateTo(0f, tween(700, easing = LinearOutSlowInEasing)) }
        delay(180)
        arrival.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 110f))
    }

    val measurer = rememberTextMeasurer()
    val script = FontFamily(Font(Res.font.great_vibes))
    val text = remember(to, from, quote, script) { PostcardText(measurer, script, newYear, greeting, to, from, quote, postmark) }

    // the photo gets its own lights and its own snow, which has been falling for a while and lies along the bottom
    val weather = remember {
        val frame = GlobeView(PHOTO_FRAME_W, PHOTO_FRAME_W * PHOTO_H / PHOTO_W).also {
            it.time = view.time
            it.yaw = view.yaw
        }
        val string = FairyLights().also {
            it.hangFrom = -4f
            it.hang(frame.width, frame.height)
            repeat(90) { _ -> it.step(frame.time, shake = 0f, turn = 0f) }
        }
        val snow = SettlingSnow().also {
            // wider than the photo, so the rounded ends are out of the picture
            it.setDock(Rect(-40f, frame.height, frame.width + 40, frame.height + 43), newYear)
            repeat(900) { _ -> it.step(frame, newYear) }
        }
        return@remember { scope: DrawScope ->
            string.draw(scope, frame, newYear)
            snow.drawFar(scope, frame, newYear)
            snow.drawNear(scope, frame, newYear)
        }
    }

    val sharer = rememberCardSharer()
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    fun share() {
        val taken = photo ?: return
        scope.launch {
            error = null
            runCatching {
                val card = printCard { postcard(text, taken, newYear, weather) }
                sharer.share(card, greeting.lowercase().replace(' ', '-') + ".png", "$greeting! “${quote.text}” ${quote.author}" + if (text.signed) "\nFrom ${from.trim()}" else "")
            }.onFailure {
                println("Could not share the postcard: $it")
                error = "That didn't work. Please try again."
            }
        }
    }

    // the card leaves upward, like something being posted
    val departure = remember { Animatable(0f) }
    var leaving by remember { mutableStateOf(false) }
    fun close() {
        if (leaving) return
        leaving = true
        onLeaving()
        scope.launch {
            departure.animateTo(1f, tween(420, easing = CubicBezierEasing(0.5f, -0.25f, 0.8f, 0.6f)))
            onClose()
        }
    }

    val toFocus = remember { FocusRequester() }
    val fromFocus = remember { FocusRequester() }

    FullScreenDialog(onDismissRequest = ::close) {
        val focus = LocalFocusManager.current // the dialog has its own
        // the keyboard is up: the buttons make room, and the card shrinks to stay fully in view above it
        val typing = WindowInsets.ime.getBottom(LocalDensity.current) > with(LocalDensity.current) { 100.dp.toPx() }
        LaunchedEffect(typing) { if (!typing) focus.clearFocus() } // no cursor left blinking on the card
        val straight by animateFloatAsState(if (typing) 1f else 0f)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawRect(Color.Black, alpha = 0.5f * arrival.value.coerceIn(0f, 1f) * (1 - departure.value).coerceIn(0f, 1f)) }
                .pointerInput(typing) { detectTapGestures { if (typing) focus.clearFocus() else close() } }
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            val shape = Paper.width / Paper.height
            val full = min(min(maxWidth - 36.dp, 430.dp), ((view.height - 230).coerceAtLeast(240f) * shape).dp)
            // on a very short screen it scrolls rather than getting too small to read
            val squeezed = min(full, max((maxHeight - 20.dp) * shape, full * 0.6f))
            val width = lerp(full, squeezed, straight)
            val density = LocalDensity.current
            val unit = with(density) { width.toPx() } / Paper.width
            var resting by remember { mutableStateOf(Offset.Zero) }

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .onPlaced { resting = it.positionInRoot() }
                        .graphicsLayer {
                            val left = 1 - arrival.value
                            // where the card has to be for its photo to cover the real globe exactly
                            val larger = view.unit.dp.toPx() / (PHOTO_UNIT * unit)
                            val middle = Offset(size.width, size.height) / 2f
                            val ball = Offset(Photo.center.x - Paper.left, Photo.center.y - 0.111f * PHOTO_UNIT - Paper.top) * unit
                            val start = view.ball * 1.dp.toPx() - resting - middle - (ball - middle) * larger
                            val gone = departure.value
                            translationX = left * start.x
                            translationY = left * start.y - gone * ((view.height * 0.5f).dp.toPx() + size.height / 2)
                            rotationZ = -1.6f * (1 - straight) * arrival.value + gone * 9
                            scaleX = (1 + left * (larger - 1)) * (1 - 0.18f * gone)
                            scaleY = scaleX
                        }
                        .size(width, width / shape)
                        .pointerInput(to.isEmpty(), photo) {
                            if (photo == null) return@pointerInput
                            // anywhere on the card will do: start with the name that is still missing
                            detectTapGestures { (if (to.isEmpty()) toFocus else fromFocus).requestFocus() }
                        },
                ) {
                    val taken = photo
                    if (taken != null) {
                        Canvas(
                            Modifier.fillMaxSize().semantics {
                                contentDescription = "Postcard: $greeting. ${quote.text} ${quote.author}"
                            },
                        ) {
                            scale(unit, unit, Offset.Zero) {
                                translate(-Paper.left, -Paper.top) { postcard(text, taken, newYear, weather, forScreen = true) }
                            }
                        }
                        NameField(
                            CardName.To, to, { to = it }, text.to, text.ink, unit, ImeAction.Next,
                            Modifier.focusRequester(toFocus).cardPlace(CARD_LEFT, text.nameTop, CARD_TEXT_W, unit),
                        )
                        NameField(
                            CardName.From, from, { from = it; onSenderChange(it) }, text.from, text.ink, unit, ImeAction.Done,
                            Modifier.focusRequester(fromFocus).cardPlace(CARD_RIGHT - CARD_SIGN_W, text.fromTop, CARD_SIGN_W, unit),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !typing,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier
                            .graphicsLayer { alpha = ((arrival.value - 0.5f) * 2).coerceIn(0f, 1f) * (1 - departure.value * 2.5f).coerceIn(0f, 1f) }
                            .padding(top = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Text(
                            text = error ?: "Tap a name to change it",
                            color = if (error != null) Color(0xFFFFB3A6) else Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HudIconButton(Res.drawable.ic_close, "Close", size = 50.dp, onClick = ::close)
                            Surface(shape = RoundedCornerShape(50), color = GlassSurface, border = BorderStroke(1.dp, GlassBorder)) {
                                Row(Modifier.padding(7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    DockPillButton(
                                        icon = Res.drawable.ic_quote,
                                        label = "New quote",
                                        isActive = false,
                                        onClick = { quoteIndex = (quoteIndex + 1) % quotes.size },
                                    )
                                    DockPillButton(
                                        icon = Res.drawable.ic_share,
                                        label = sharer.label,
                                        isActive = true,
                                        accentColor = FestiveAccent,
                                        accentContainer = FestiveContainer,
                                        onClick = ::share,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            if (photo == null) viewfinder(view, aim.value)
            drawRect(Color.White, alpha = flash.value)
        }
    }
}

/** Corner brackets that close in on what the photo will show, and a focus mark that turns gold when they lock. */
private fun DrawScope.viewfinder(view: GlobeView, aim: Float) = scale(density, density, Offset.Zero) {
    val frame = view.unit / PHOTO_UNIT
    val wide = min(frame * Photo.width, view.width - 36) / 2
    val high = min(frame * Photo.height, view.height - 160) / 2
    val loose = 1 + (1 - aim) * 0.22f
    val middle = Offset(view.width / 2, view.height / 2)
    val seen = (aim * 2).coerceIn(0f, 1f)
    drawRect(Color.Black, size = Size(view.width, view.height), alpha = 0.22f * seen)
    for (x in listOf(-1, 1)) for (y in listOf(-1, 1)) {
        val corner = middle + Offset(x * wide, y * high) * loose
        val arm = 30f
        for (end in listOf(Offset(-x * arm, 0f), Offset(0f, -y * arm))) {
            drawLine(Color.White, corner, corner + end, strokeWidth = 3f, cap = StrokeCap.Round, alpha = seen)
        }
    }
    val mark = 68f * (1 + (1 - aim) * 0.6f)
    drawRoundRect(
        if (aim > 0.9f) FestiveAccent else Color.White,
        view.ball - Offset(mark, mark) / 2f, Size(mark, mark), CornerRadius(10f), style = Stroke(1.8f), alpha = seen,
    )
}

/** Puts a field at a place given in card units. */
private fun Modifier.cardPlace(x: Float, y: Float, width: Int, unit: Float) = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints.fixedWidth((width * unit).roundToInt()))
    layout(placeable.width, placeable.height) {
        placeable.place(((x - Paper.left) * unit).roundToInt(), ((y - Paper.top) * unit).roundToInt())
    }
}

/** A name written straight on the paper, on a dotted line. [printed] is the same name as the sent card will show it. */
@Composable
private fun NameField(
    kind: CardName,
    name: String,
    onChange: (String) -> Unit,
    printed: TextLayoutResult,
    ink: Color,
    unit: Float,
    imeAction: ImeAction,
    modifier: Modifier,
) {
    val style = printed.layoutInput.style
    val end = kind == CardName.From
    val focus = LocalFocusManager.current
    BasicTextField(
        value = name,
        onValueChange = { onChange(it.replace("\n", "").take(MAX_NAME)) },
        singleLine = true,
        textStyle = style.copy(
            fontSize = with(LocalDensity.current) { (style.fontSize.value * unit).toSp() },
            textAlign = if (end) TextAlign.End else TextAlign.Start,
        ),
        cursorBrush = SolidColor(ink),
        visualTransformation = remember(kind) { Around(kind) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = modifier
            .semantics { contentDescription = if (end) "From: your name" else "To: their name" }
            .drawBehind {
                val line = printed.size.width * unit
                val start = if (end) size.width - line else 0f
                drawLine(
                    CardInk.copy(alpha = 0.4f),
                    Offset(start, size.height), Offset(start + line, size.height),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
                )
            },
    )
}

/** Shows a typed name with its printed words around it, and a pale example until there is one. */
private class Around(private val kind: CardName) : VisualTransformation {
    override fun filter(text: AnnotatedString) = TransformedText(
        buildAnnotatedString {
            append(kind.before)
            if (text.isEmpty()) withStyle(SpanStyle(CardInk.copy(alpha = 0.45f))) { append(kind.empty) } else append(text)
            append(kind.after)
        },
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = offset + kind.before.length
            override fun transformedToOriginal(offset: Int) = (offset - kind.before.length).coerceIn(0, text.length)
        },
    )
}
