package com.jasmeet.shaderlab.snowglobe

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

internal class Quote(val text: String, val author: String)

// all out of copyright, so they can go on a card
internal val ChristmasQuotes = listOf(
    Quote("I will honour Christmas in my heart, and try to keep it all the year.", "Charles Dickens"),
    Quote("Happy Christmas to all, and to all a good night!", "Clement Clarke Moore"),
    Quote("I heard the bells on Christmas Day their old, familiar carols play.", "Henry Wadsworth Longfellow"),
)
internal val NewYearQuotes = listOf(
    Quote("Ring out the old, ring in the new, ring, happy bells, across the snow.", "Alfred, Lord Tennyson"),
    Quote("We'll tak a cup o' kindness yet, for auld lang syne.", "Robert Burns"),
    Quote("Hope is the thing with feathers that perches in the soul.", "Emily Dickinson"),
)

internal const val CARD_W = 1000
internal const val CARD_H = 1450
internal val Paper = Rect(40f, 40f, 960f, 1410f)
internal val Photo = Rect(80f, 80f, 920f, 960f)
private val Stamp = Rect(744f, 1000f, 904f, 1196f)
internal const val CARD_LEFT = 84f // where the words start
internal const val CARD_TEXT_W = 580 // stops short of the postmark
internal const val CARD_RIGHT = 912f // where the signature ends
internal const val CARD_SIGN_W = 480
internal val CardInk = Color(0xFF43342D)

// the globe is rendered a little smaller than it's printed: it costs a second of CPU off Android
internal const val PHOTO_W = 630
internal const val PHOTO_H = 660


/** One shader unit on the card's photo, in card units (see GlobeView.unit). */
internal val PHOTO_UNIT = Photo.height * 0.8f

private val PaperShape = perforated(Paper, 10f)
private val StampShape = perforated(Stamp, 6f)

/** A rectangle with half circles punched out along its edges, like a stamp. */
private fun perforated(rect: Rect, hole: Float): Path {
    val holes = Path()
    fun punch(x: Float, y: Float) = holes.addOval(Rect(Offset(x, y), hole))
    val across = (rect.width / (hole * 3)).roundToInt()
    val down = (rect.height / (hole * 3)).roundToInt()
    for (i in 0..across) listOf(rect.top, rect.bottom).forEach { punch(rect.left + rect.width * i / across, it) }
    for (i in 0..down) listOf(rect.left, rect.right).forEach { punch(it, rect.top + rect.height * i / down) }
    return Path.combine(PathOperation.Difference, Path().apply { addRect(rect) }, holes)
}

/** The two names a card has room for, and the words printed around them. */
internal enum class CardName(val before: String, val empty: String, val after: String) {
    To("Dear ", "friend", ","),
    From("From ", "your name", "\u00A0"); // the script font's last letter leans out of its box

    fun written(name: String) = before + name.trim().ifEmpty { empty } + after
}

/** The words of a card, measured once per edit. */
internal class PostcardText(
    measurer: TextMeasurer,
    script: FontFamily,
    newYear: Boolean,
    greeting: String,
    to: String,
    from: String,
    quote: Quote,
    postmark: Pair<String, String>,
) {
    val ink = if (newYear) Color(0xFF1C2862) else Color(0xFF8C1A1A)
    private val unit = Density(1f)

    private val fit: (String, Int, TextStyle) -> TextLayoutResult = { text, width, style ->
        // one line, shrunk until it fits
        var size = style.fontSize.value
        var layout: TextLayoutResult
        do {
            layout = measurer.measure(text, style.copy(fontSize = size.sp), softWrap = false, maxLines = 1, density = unit)
            size *= 0.93f
        } while (layout.size.width > width && size > 20)
        layout
    }

    val greeting = fit(greeting, CARD_TEXT_W, TextStyle(ink, 92.sp, fontFamily = script))
    val to = fit(CardName.To.written(to), CARD_TEXT_W, TextStyle(CardInk, 54.sp, fontFamily = script))
    val from = fit(CardName.From.written(from), CARD_SIGN_W, TextStyle(CardInk, 54.sp, fontFamily = script))

    /** Nobody wants "From your name" on a card that was sent. */
    val signed = from.isNotBlank()
    val quote = measurer.measure(
        "“${quote.text}”",
        TextStyle(CardInk, 33.sp, fontStyle = FontStyle.Italic, lineHeight = 43.sp),
        constraints = Constraints(maxWidth = CARD_TEXT_W),
        density = unit,
    )
    val author = measurer.measure(quote.author, TextStyle(ink, 24.sp, FontWeight.SemiBold), density = unit)
    val postmark = measurer.measure(
        "${postmark.first}\n${postmark.second}",
        TextStyle(ink, 23.sp, FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 26.sp),
        density = unit,
    )

    val greetingTop = 972f
    val nameTop = greetingTop + this.greeting.size.height - 8
    val quoteTop = nameTop + this.to.size.height + 10
    val authorTop = quoteTop + this.quote.size.height + 6
    val fromTop = Paper.bottom - 26 - this.from.size.height
}

/**
 * Draws the card in a CARD_W x CARD_H space.
 * [forScreen] leaves out the table around the card, and the names, which are text fields there.
 */
internal fun DrawScope.postcard(
    text: PostcardText,
    photo: ImageBitmap,
    newYear: Boolean,
    weather: (DrawScope) -> Unit,
    forScreen: Boolean = false,
) {
    val table = if (newYear) Color(0xFF0C1233) else Color(0xFF2B0F0B)
    val paper = Color(0xFFFBF6EE)
    if (!forScreen) drawRect(table, size = Size(CARD_W.toFloat(), CARD_H.toFloat()))
    translate(0f, 8f) { drawPath(PaperShape, Color.Black, alpha = 0.25f) }
    drawPath(PaperShape, paper)

    drawImage(
        photo,
        dstOffset = IntOffset(Photo.left.toInt(), Photo.top.toInt()),
        dstSize = IntSize(Photo.width.toInt(), Photo.height.toInt()),
    )
    clipRect(Photo.left, Photo.top, Photo.right, Photo.bottom) {
        translate(Photo.left, Photo.top) { scale(Photo.width / PHOTO_FRAME_W, Photo.width / PHOTO_FRAME_W, Offset.Zero) { weather(this) } }
    }

    drawText(text.greeting, topLeft = Offset(CARD_LEFT, text.greetingTop))
    if (!forScreen) {
        drawText(text.to, topLeft = Offset(CARD_LEFT, text.nameTop))
        if (text.signed) drawText(text.from, topLeft = Offset(CARD_RIGHT - text.from.size.width, text.fromTop))
    }
    drawText(text.quote, topLeft = Offset(CARD_LEFT, text.quoteTop))
    drawText(text.author, topLeft = Offset(CARD_LEFT, text.authorTop))

    // a stamp with the same globe on it, and today's postmark
    translate(0f, 3f) { drawPath(StampShape, Color.Black, alpha = 0.2f) }
    drawPath(StampShape, Color.White)
    val face = Rect(Stamp.left + 14, Stamp.top + 14, Stamp.right - 14, Stamp.bottom - 14)
    val w = (PHOTO_W * 0.68f).toInt()
    val h = (w * face.height / face.width).toInt()
    drawImage(
        photo,
        srcOffset = IntOffset((PHOTO_W - w) / 2, (PHOTO_H * 0.94f).toInt() - h),
        srcSize = IntSize(w, h),
        dstOffset = IntOffset(face.left.toInt(), face.top.toInt()),
        dstSize = IntSize(face.width.toInt(), face.height.toInt()),
    )
    val mark = Offset(Stamp.left - 4, Stamp.bottom - 10)
    rotate(-12f, mark) {
        drawCircle(paper, 62f, mark, alpha = 0.55f)
        for (r in listOf(62f, 48f)) drawCircle(text.ink, r, mark, alpha = 0.75f, style = Stroke(3.5f))
        drawText(text.postmark, topLeft = mark - Offset(text.postmark.size.width / 2f, text.postmark.size.height / 2f), alpha = 0.8f)
    }
}

/** The lights and snow on the photo live in a space this wide (dp), the size of a phone screen. */
internal const val PHOTO_FRAME_W = 420f

internal fun printCard(draw: DrawScope.() -> Unit): ImageBitmap = ImageBitmap(CARD_W, CARD_H).also {
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(it), Size(CARD_W.toFloat(), CARD_H.toFloat()), draw)
}
