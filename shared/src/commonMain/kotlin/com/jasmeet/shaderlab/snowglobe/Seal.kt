package com.jasmeet.shaderlab.snowglobe

/*
 * Each globe stays sealed, a blizzard behind the glass, until its day. From then on it is open for good.
 * shortcut: trusts the device's clock, so changing the date opens it early; fine for a surprise.
 */

/** Seconds until this globe opens; 0 or less when it is open. */
internal fun GlobeTheme.opensIn(): Long = secondsUntil(opens.first, opens.second, opens.third)

/** The globe for today, as long as it is open. */
internal fun themeToday(): GlobeTheme {
    val (_, month, day) = today()
    return themeFor(month, day).takeIf { it.opensIn() <= 0 } ?: GlobeTheme.CHRISTMAS
}

/** What is engraved on a sealed globe: "5 days 04:12:33", and only the clock on the last day. */
internal fun countdown(seconds: Long): String {
    val days = seconds / 86_400
    val clock = listOf(seconds / 3600 % 24, seconds / 60 % 60, seconds % 60).joinToString(":") { it.toString().padStart(2, '0') }
    return when (days) {
        0L -> clock
        1L -> "1 day $clock"
        else -> "$days days $clock"
    }
}
