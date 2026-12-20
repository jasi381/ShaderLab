package com.jasmeet.shaderlab.snowglobe

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val FLIGHT = 8f // seconds Santa spends on one trip
private const val REST = 9f // seconds back inside before the next one
private const val CLOCK = 14f // the shader's clock strikes twelve once per CLOCK seconds...
private const val STRIKE = 12.88f // ...at this point (0.92 of it)

/** What gets out of the globe: Santa circles it once (Christmas), fireworks fill the sky at twelve (New Year). */
internal class Escape {
    private class Dust(var x: Float, var y: Float, val vx: Float, var vy: Float, val seed: Float, val behind: Boolean) {
        var life = 1f
    }

    private class Rocket(var delay: Float, val from: Offset, val to: Offset) {
        var t = 0f
    }

    private class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Int, val seed: Float) {
        var life = 1f
    }

    private class Flash(val at: Offset) {
        var life = 1f
    }

    /** While true the shader hides its own sleigh. */
    var flying = false
        private set
    private var flight = 0f
    private var nextFlight = REST / 2
    private var strikes = 0
    private val dust = mutableListOf<Dust>()
    private val rockets = mutableListOf<Rocket>()
    private val sparks = mutableListOf<Spark>()
    private val flashes = mutableListOf<Flash>()

    fun restart(view: GlobeView, newYear: Boolean) {
        flying = false
        nextFlight = view.time + REST / 2
        strikes = strikesAt(view.time)
        dust.clear()
        rockets.clear()
        sparks.clear()
        flashes.clear()
        if (newYear) launch(view, 5)
    }

    private fun strikesAt(time: Float) = floor((time - STRIKE) / CLOCK).toInt()

    private fun launch(view: GlobeView, count: Int) = repeat(count) { i ->
        rockets += Rocket(
            delay = i * 0.32f,
            from = Offset(view.ball.x + jitter() * view.ballRadius, view.ball.y - view.ballRadius * 0.8f),
            to = Offset(view.width * (0.14f + 0.72f * ((i * 0.381f + 0.2f) % 1f)), view.height * (0.12f + 0.24f * Random.nextFloat())),
        )
    }

    // ---- Santa ----

    /** Camera-space position at [q] (0..1) of the trip. It starts and ends on the circle the shader flies him on. */
    private fun santaAt(q: Float, view: GlobeView): Triple<Float, Float, Float> {
        val t = view.time + (q - flight) * FLIGHT
        val angle = t * 0.45f + TAU * smooth(q)
        val out = sin(PI.toFloat() * q.coerceIn(0f, 1f)).coerceAtLeast(0f)
        val r = 0.42f + 0.83f * sqrt(out)
        val x = cos(angle) * r
        val z = sin(angle) * r
        val a = view.camera
        return Triple(x * cos(a) - z * sin(a), 0.2f + 0.04f * sin(t * 1.3f) + 0.42f * out, x * sin(a) + z * cos(a))
    }

    private class Sleigh(val at: Offset, val scale: Float, val direction: Float, val squeeze: Float, val tilt: Float, val distance: Float, val hidden: Boolean, val behind: Boolean)

    private fun sleigh(view: GlobeView): Sleigh {
        val (x, y, z) = santaAt(flight, view)
        val (x2, y2, z2) = santaAt(flight + 0.004f, view)
        val here = view.project(x, y, z)
        val there = view.project(x2, y2, z2).at - here.at
        val full = (hypot(x2 - x, z2 - z) * here.scale).coerceAtLeast(0.001f)
        val distance = sqrt(x * x + y * y + z * z)
        return Sleigh(
            at = here.at,
            scale = here.scale * 0.92f,
            direction = if (there.x < 0) -1f else 1f,
            // turning toward or away from the viewer makes the sleigh look shorter
            squeeze = (abs(there.x) / full).coerceIn(0.45f, 1f),
            tilt = (there.y / full * 0.6f).coerceIn(-0.4f, 0.4f),
            distance = distance,
            hidden = distance > 1 && z < 0 && view.onGlass(here.at),
            behind = z < 0,
        )
    }

    fun step(view: GlobeView, newYear: Boolean) {
        if (newYear) {
            val now = strikesAt(view.time)
            if (now != strikes) {
                strikes = now
                launch(view, 7)
            }
        } else if (!flying && view.time > nextFlight) {
            flying = true
            flight = 0f
        }
        if (flying) {
            flight += STEP / FLIGHT
            if (flight >= 1) {
                flying = false
                nextFlight = view.time + REST
            } else {
                val s = sleigh(view)
                if (!s.hidden) repeat(3) {
                    dust += Dust(
                        s.at.x - s.direction * s.scale * 0.13f * s.squeeze + jitter() * 8, s.at.y + jitter() * 10,
                        jitter() * 16, Random.nextFloat() * 18, Random.nextFloat(), s.behind,
                    )
                }
            }
        }
        dust.removeAll { d ->
            d.life -= STEP * 0.55f
            d.x += d.vx * STEP
            d.y += d.vy * STEP
            d.vy += 22 * STEP
            d.life <= 0
        }
        rockets.removeAll { r ->
            r.delay -= STEP
            if (r.delay <= 0) r.t += STEP / 0.75f
            (r.t >= 1).also { if (it) explode(r.to, view) }
        }
        val drag = exp(-1.9f * STEP)
        sparks.removeAll { s ->
            s.life -= STEP * 0.5f
            s.vx *= drag
            s.vy = s.vy * drag + 60 * STEP
            s.x += s.vx * STEP
            s.y += s.vy * STEP
            s.life <= 0
        }
        flashes.removeAll { f ->
            f.life -= STEP * 2.4f
            f.life <= 0
        }
    }

    private fun explode(at: Offset, view: GlobeView) {
        val color = Random.nextInt(3)
        val speed = view.unit * (0.42f + Random.nextFloat() * 0.28f)
        repeat(76) { i ->
            val a = Random.nextFloat() * TAU
            val v = speed * sqrt(Random.nextFloat())
            sparks += Spark(at.x, at.y, cos(a) * v, sin(a) * v, if (i % 6 == 0) 1 else color, Random.nextFloat())
        }
        flashes += Flash(at)
    }

    fun draw(scope: DrawScope, view: GlobeView) = with(scope) {
        if (flying) {
            val s = sleigh(view)
            if (!s.hidden) withTransform({
                translate(s.at.x, s.at.y)
                scale(s.squeeze, 1f, Offset.Zero)
                rotate(s.tilt * 57.3f, Offset.Zero)
                scale(s.direction * s.scale, -s.scale, Offset.Zero)
            }) { santa(view.time) }
            val crossing = 1 - abs(s.distance - 1) / 0.12f
            glow(WhiteGlow, s.at, view.unit * 0.16f, crossing * 0.9f)
        }
        for (d in dust) {
            val at = Offset(d.x, d.y)
            if (d.behind && view.onGlass(at)) continue
            val twinkle = 0.5f + 0.5f * sin(view.time * 18 + d.seed * 40)
            glow(NewYearGlows[if (d.seed < 0.5f) 0 else 1], at, (2 + 6 * d.seed) * d.life * view.unit / 420, d.life * twinkle)
        }
        for (r in rockets) if (r.delay <= 0) {
            val climbed = 1 - (1 - r.t) * (1 - r.t)
            for (j in 0 until 7) {
                val u = (climbed - j * 0.035f).coerceAtLeast(0f)
                glow(NewYearGlows[1], r.from + (r.to - r.from) * u, 6 - j * 0.6f, 0.8f - j * 0.11f)
            }
        }
        for (f in flashes) {
            glow(NewYearGlows[1], f.at, view.unit * 0.5f * (1.2f - f.life * 0.4f), f.life * 0.55f)
            // and its reflection on the glass
            glow(NewYearGlows[0], Offset(view.ball.x + (f.at.x - view.ball.x) * 0.35f, view.ball.y - view.ballRadius * 0.9f), view.ballRadius * 0.35f, f.life * 0.5f)
        }
        for (s in sparks) {
            val alpha = s.life * if (s.life < 0.45f) 0.4f + 0.6f * abs(sin(view.time * 20 + s.seed * 50)) else 1f
            drawLine(
                NewYearLights[s.color], Offset(s.x, s.y), Offset(s.x - s.vx * 0.06f, s.y - s.vy * 0.06f),
                strokeWidth = 1.7f, cap = StrokeCap.Round, alpha = alpha, blendMode = BlendMode.Plus,
            )
            if (s.seed < 0.4f) glow(NewYearGlows[s.color], Offset(s.x, s.y), 7f, s.life * 0.8f)
        }
    }
}

private val Red = Color(0xFFD81E22)
private val Gold = Color(0xFFE2B04E)
private val Deer = Color(0xFF8A5429)
private val Leg = Color(0xFF7B4A25)
private val Antler = Color(0xFFECD9AE)

private val Sled = Path().apply {
    moveTo(-0.125f, 0.085f)
    quadraticTo(-0.125f, -0.04f, -0.06f, -0.04f)
    lineTo(0.06f, -0.04f)
    quadraticTo(0.12f, -0.03f, 0.11f, 0.045f)
    quadraticTo(0.07f, 0.012f, 0.02f, 0.018f)
    lineTo(-0.07f, 0.02f)
    quadraticTo(-0.1f, 0.03f, -0.1f, 0.085f)
    close()
}
private val Hat = Path().apply {
    moveTo(-0.02f, 0.13f)
    lineTo(0.03f, 0.134f)
    lineTo(-0.02f, 0.185f)
    close()
}

/** The shader's sleigh, redrawn in its own units: x is the direction of travel, y is up. */
private fun DrawScope.santa(time: Float) {
    fun oval(color: Color, x: Float, y: Float, rx: Float, ry: Float = rx) =
        drawOval(color, Offset(x - rx, y - ry), Size(rx * 2, ry * 2))

    fun line(color: Color, width: Float, vararg p: Float) {
        val path = Path().apply {
            moveTo(p[0], p[1])
            for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1])
        }
        drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    line(Gold, 0.008f, 0.06f, 0.03f, 0.2f, 0.05f, 0.46f, 0.05f) // reins
    line(Gold, 0.011f, -0.12f, -0.075f, 0.09f, -0.075f, 0.125f, -0.045f) // runner
    line(Gold, 0.008f, -0.06f, -0.07f, -0.06f, -0.03f)
    line(Gold, 0.008f, 0.05f, -0.07f, 0.05f, -0.03f)
    oval(Color(0xFF8A5F34), -0.085f, 0.075f, 0.045f) // sack
    drawPath(Sled, Color(0xFFC5161C))
    line(Color(0xFFF2C66A), 0.008f, -0.1f, 0.022f, 0.02f, 0.018f, 0.08f, 0.016f)
    oval(Red, -0.01f, 0.06f, 0.045f, 0.05f)
    oval(Color(0xFFF7C6A8), 0.008f, 0.118f, 0.024f)
    oval(Color.White, 0.018f, 0.1f, 0.024f, 0.022f)
    drawPath(Hat, Red)
    line(Color.White, 0.012f, -0.018f, 0.13f, 0.028f, 0.134f)
    oval(Color.White, -0.022f, 0.184f, 0.011f)
    for (i in 0..1) {
        val x = 0.24f + i * 0.15f
        val g = sin(time * 9 + i * 1.7f) * 0.02f // gallop
        line(Leg, 0.011f, x - 0.035f, 0.03f, x - 0.05f - g, -0.035f)
        line(Leg, 0.011f, x - 0.025f, 0.03f, x - 0.012f + g, -0.035f)
        line(Leg, 0.011f, x + 0.035f, 0.03f, x + 0.055f + g, -0.03f)
        line(Leg, 0.011f, x + 0.03f, 0.03f, x + 0.022f - g, -0.035f)
        oval(Deer, x, 0.042f, 0.055f, 0.026f)
        line(Deer, 0.024f, x + 0.04f, 0.05f, x + 0.06f, 0.088f)
        oval(Deer, x + 0.074f, 0.094f, 0.024f, 0.014f)
        line(Antler, 0.006f, x + 0.056f, 0.104f, x + 0.048f, 0.142f, x + 0.034f, 0.152f)
        line(Antler, 0.006f, x + 0.05f, 0.128f, x + 0.066f, 0.15f)
    }
    oval(Color(0xFFFF3B28), 0.486f, 0.092f, 0.0095f) // Rudolph
}
