package com.jasmeet.shaderlab.snowglobe

import java.util.Calendar

internal actual fun today(): Triple<Int, Int, Int> {
    val c = Calendar.getInstance()
    return Triple(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
}

internal actual fun secondsUntil(year: Int, month: Int, day: Int): Long {
    val midnight = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day)
    }
    return (midnight.timeInMillis - System.currentTimeMillis() + 999).floorDiv(1000L)
}
