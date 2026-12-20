package com.jasmeet.shaderlab

import com.jasmeet.shaderlab.snowglobe.countdown
import com.jasmeet.shaderlab.snowglobe.secondsUntil
import com.jasmeet.shaderlab.snowglobe.today
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SnowGlobeSealTest {

    @Test
    fun countdownShowsDaysOnlyWhileThereAreAny() {
        assertEquals("5 days 04:12:33", countdown(5 * 86_400L + 4 * 3600 + 12 * 60 + 33))
        assertEquals("1 day 00:00:00", countdown(86_400))
        assertEquals("23:59:59", countdown(86_399))
        assertEquals("00:00:01", countdown(1))
    }

    @Test
    fun opensAtLocalMidnight() {
        val (year, month, day) = today()
        val sinceMidnight = -secondsUntil(year, month, day)
        assertTrue(sinceMidnight in 0..90_000, "$sinceMidnight s since midnight") // a day can have 25 hours
        assertTrue(secondsUntil(year + 1, 1, 1) > 0)
        assertTrue(secondsUntil(year - 1, 12, 31) < 0)
    }
}
