package com.jasmeet.shaderlab.menu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import com.jasmeet.shaderlab.navigation.ShaderRoute
import com.jasmeet.shaderlab.shader.AppShader
import com.jasmeet.shaderlab.shader.Shaders
import com.jasmeet.shaderlab.ui.AccentColor
import com.jasmeet.shaderlab.ui.AmberAccent
import com.jasmeet.shaderlab.ui.FestiveAccent
import com.jasmeet.shaderlab.ui.SunsetAccent
import org.jetbrains.compose.resources.FontResource
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.bricolage_bold
import shaderlab.shared.generated.resources.great_vibes
import shaderlab.shared.generated.resources.instrument_serif_italic
import shaderlab.shared.generated.resources.italiana
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * One experiment as the menu shows it. Each has its own lettering; [size] evens them out.
 * [lift] moves the middle of the scene up by this part of the screen's height, clear of the text on a phone.
 */
internal enum class World(
    val route: ShaderRoute,
    val title: String,
    val line: String,
    val action: String,
    val accent: Color,
    val size: Float,
    val font: FontResource,
    val lettering: TextStyle,
    val lift: Float = 0f,
) {
    MANDELBROT(
        ShaderRoute.Mandelbrot,
        title = "Mandelbrot\nSet",
        line = "Keep zooming. The edge never ends.",
        action = "Zoom in",
        accent = AccentColor,
        size = 1f,
        font = Res.font.bricolage_bold,
        lettering = TextStyle(letterSpacing = (-0.04).em, lineHeight = 0.94.em),
    ),
    BLACK_HOLE(
        ShaderRoute.InterstellarBlackHole,
        title = "BLACK\nHOLE",
        line = "Gravity bends the light, so you can see behind it.",
        action = "Fall in",
        accent = AmberAccent,
        size = 1.05f,
        font = Res.font.italiana,
        lettering = TextStyle(letterSpacing = 0.16.em, lineHeight = 1.08.em),
        lift = 0.1f,
    ),
    OCEAN(
        ShaderRoute.Ocean,
        title = "Open\nOcean",
        line = "Drag the sun below the waves and a lighthouse wakes up.",
        action = "Set sail",
        accent = SunsetAccent,
        size = 1.45f,
        font = Res.font.instrument_serif_italic,
        lettering = TextStyle(letterSpacing = (-0.02).em, lineHeight = 0.86.em),
    ),
    SNOW_GLOBE(
        ShaderRoute.SnowGlobe,
        title = "Snow\nGlobe",
        line = "Shake it, watch it settle, then send it as a postcard.",
        action = "Pick it up",
        accent = FestiveAccent,
        size = 1.5f,
        font = Res.font.great_vibes,
        lettering = TextStyle(lineHeight = 0.82.em),
        lift = 0.15f,
    ),
    ;

    /** For screen readers, which would spell out a title in capitals. */
    val spokenTitle get() = title.split('\n').joinToString(" ") { it.lowercase().replaceFirstChar(Char::uppercase) }

    /** [sealed] keeps the blizzard in the snow globe. */
    fun shader(newYear: Boolean, sealed: Boolean) = when (this) {
        MANDELBROT -> AppShader(Shaders.MANDELBROT)
        BLACK_HOLE -> AppShader(Shaders.BLACK_HOLE)
        OCEAN -> AppShader(Shaders.OCEAN)
        SNOW_GLOBE -> AppShader(if (newYear) Shaders.SNOW_GLOBE_NEW_YEAR else Shaders.SNOW_GLOBE_XMAS)
            .apply { setFloat("uHide", if (sealed) 1f else 0f) }
    }

    /** A slow camera for each, starting close to where the experiment itself starts. */
    fun pose(shader: AppShader, time: Float, greeting: ImageBitmap) = with(shader) {
        when (this@World) {
            MANDELBROT -> {
                setFloat("uCenter", -0.74364f, 0.13182f)
                setFloat("uScale", 0.0045f * exp(1.1f * (1 - cos(time * 0.13f))))
                setFloat("uMaxIter", 230f)
                setFloat("uPalette", 0f)
                setFloat("uMode", 0f)
                setFloat("uJuliaC", -0.7436f, 0.1318f)
                setFloat("uOrbit", 0f)
            }
            BLACK_HOLE -> {
                setFloat("uAngles", time * 0.06f, 0.1f + 0.07f * sin(time * 0.3f))
                setFloat("uDist", 11f)
                setFloat("uStepScale", 0.09f)
            }
            OCEAN -> {
                setFloat("uLook", 0.12f * sin(time * 0.17f), -0.1f)
                setFloat("uSun", 0.04f + 0.03f * sin(time * 0.2f))
                setFloat("uSea", 1f)
            }
            SNOW_GLOBE -> {
                setImage("uText", greeting)
                setFloat("uYaw", 0.25f * sin(time * 2 * PI.toFloat() / 24))
                setFloat("uShake", 0f)
                setFloat("uTextOn", 1f)
                setFloat("uOut", 0f)
            }
        }
    }
}
