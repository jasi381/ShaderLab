package com.jasmeet.shaderlab.shader

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Surface
import org.jetbrains.skia.impl.use

// the CPU needs about half a second for the globe, which is fine off the main thread
internal actual suspend fun <T> withStillSurface(width: Int, height: Int, block: (Surface) -> T): T =
    withContext(Dispatchers.Default) { Surface.makeRasterN32Premul(width, height).use(block) }
