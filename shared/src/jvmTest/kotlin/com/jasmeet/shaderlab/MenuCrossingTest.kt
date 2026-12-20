package com.jasmeet.shaderlab

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import com.jasmeet.shaderlab.menu.World
import com.jasmeet.shaderlab.menu.entry
import kotlin.test.Test
import kotlin.test.assertTrue

class MenuCrossingTest {
    @Test
    fun everyWorldEndsUpCoveringTheWholeScreen() {
        for (screen in listOf(Size(1080f, 2400f), Size(1200f, 760f), Size(2400f, 1080f))) {
            val lens = Rect(Offset(screen.width * 0.2f, screen.height - 140f), 75f)
            for (world in World.entries) {
                val left = Path.combine(
                    PathOperation.Difference,
                    Path().apply { addRect(Rect(Offset.Zero, screen)) },
                    world.entry(1f, lens, screen),
                )
                assertTrue(left.isEmpty, "$world leaves ${left.getBounds()} of $screen")
            }
        }
    }
}
