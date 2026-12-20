package com.jasmeet.shaderlab.snowglobe

/** Today's local date as (year, month 1..12, day of month). */
internal expect fun today(): Triple<Int, Int, Int>

/** Seconds until local midnight at the start of that day, rounded up; 0 or less once it has come. */
internal expect fun secondsUntil(year: Int, month: Int, day: Int): Long
