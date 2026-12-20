package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** Everything Canvas draws outside the glass, moving on the shader's clock. All sizes are in dp. */
internal class GlobeAir {
    val view = GlobeView()
    val lights = FairyLights()
    val snow = SettlingSnow()
    val frost = Frost()
    private val escape = Escape()

    /** Read it while drawing: it changes on every frame. */
    var frame by mutableIntStateOf(0)
        private set

    private var newYear = false
    private var shake = 0f
    private var turn = 0f
    private var behind = 0f // time not stepped through yet

    /** While sealed nothing gets out, which would give away what is inside. */
    var sealed = true
        set(value) {
            if (field && !value) escape.restart(view, newYear)
            field = value
        }

    /** The sleigh is outside, so the shader must not draw it inside too. */
    val santaOutside get() = !sealed && escape.flying

    fun resize(width: Float, height: Float) {
        view.width = width
        view.height = height
        lights.hang(width, height)
    }

    fun setTheme(newYear: Boolean) {
        if (newYear == this.newYear) return
        this.newYear = newYear
        snow.clearAir()
        snow.settle(newYear)
        escape.restart(view, newYear)
        if (!newYear) frost.regrow()
    }

    fun shake(strength: Float) {
        shake = max(shake, strength)
        snow.burst(view, strength)
    }

    fun touch(from: Offset, to: Offset) {
        turn += (to.x - from.x) * 0.35f
        if (!newYear) frost.wipe(from, to)
    }

    fun advance(time: Float) {
        // after a long gap (app in the background) carry on from here instead of catching up
        behind = min(behind + time - view.time, 3 * STEP)
        view.time = time
        while (behind >= STEP) {
            behind -= STEP
            lights.step(time, shake, turn)
            snow.step(view, newYear)
            if (!sealed) escape.step(view, newYear)
            if (!newYear) frost.step()
            shake *= exp(-1.1f * STEP)
            turn *= exp(-6 * STEP)
        }
        frame++
    }

    /** Behind the controls. */
    fun drawFar(scope: DrawScope) {
        if (!sealed) escape.draw(scope, view)
        lights.draw(scope, view, newYear)
        snow.drawFar(scope, view, newYear)
    }

    /** In front of the controls. */
    fun drawNear(scope: DrawScope) = snow.drawNear(scope, view, newYear)
}
