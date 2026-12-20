package com.jasmeet.shaderlab

import com.jasmeet.shaderlab.snowglobe.GlobeTheme
import com.jasmeet.shaderlab.snowglobe.themeFor
import kotlin.test.Test
import kotlin.test.assertEquals

class SnowGlobeThemeTest {

    @Test
    fun newYearRunsFrom27DecemberTo6January() {
        assertEquals(GlobeTheme.CHRISTMAS, themeFor(12, 26))
        assertEquals(GlobeTheme.NEW_YEAR, themeFor(12, 27))
        assertEquals(GlobeTheme.NEW_YEAR, themeFor(12, 31))
        assertEquals(GlobeTheme.NEW_YEAR, themeFor(1, 6))
        assertEquals(GlobeTheme.CHRISTMAS, themeFor(1, 7))
        assertEquals(GlobeTheme.CHRISTMAS, themeFor(11, 30))
    }
}
