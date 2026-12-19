package com.jasmeet.shaderlab.snowglobe

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.timeIntervalSinceNow
import kotlin.math.ceil

internal actual fun today(): Triple<Int, Int, Int> {
    val parts = NSCalendar.currentCalendar.components(
        NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
        fromDate = NSDate(),
    )
    return Triple(parts.year.toInt(), parts.month.toInt(), parts.day.toInt())
}

internal actual fun secondsUntil(year: Int, month: Int, day: Int): Long {
    val parts = NSDateComponents()
    parts.year = year.toLong()
    parts.month = month.toLong()
    parts.day = day.toLong()
    return ceil(NSCalendar.currentCalendar.dateFromComponents(parts)!!.timeIntervalSinceNow).toLong()
}
