package com.jasmeet.shaderlab.snowglobe

import kotlin.js.ExperimentalWasmJsInterop

internal actual fun today(): Triple<Int, Int, Int> = Triple(year(), month(), day())

@OptIn(ExperimentalWasmJsInterop::class)
private fun year(): Int = js("new Date().getFullYear()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun month(): Int = js("new Date().getMonth() + 1")

@OptIn(ExperimentalWasmJsInterop::class)
private fun day(): Int = js("new Date().getDate()")

internal actual fun secondsUntil(year: Int, month: Int, day: Int): Long = secondsTo(year, month, day).toLong()

@OptIn(ExperimentalWasmJsInterop::class)
private fun secondsTo(year: Int, month: Int, day: Int): Double =
    js("Math.ceil((new Date(year, month - 1, day) - new Date()) / 1000)")
