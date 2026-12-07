package com.jasmeet.shaderlab.snowglobe

import kotlin.js.ExperimentalWasmJsInterop

internal actual fun today(): Triple<Int, Int, Int> = Triple(year(), month(), day())

@OptIn(ExperimentalWasmJsInterop::class)
private fun year(): Int = js("new Date().getFullYear()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun month(): Int = js("new Date().getMonth() + 1")

@OptIn(ExperimentalWasmJsInterop::class)
private fun day(): Int = js("new Date().getDate()")
