package com.jasmeet.shaderlab

import com.jasmeet.shaderlab.shader.Shaders
import org.jetbrains.skia.RuntimeEffect
import kotlin.test.Test

class ShaderCompileTest {

    // Skia's SkSL compiler runs on desktop and iOS; a syntax or type error throws here.
    @Test
    fun allShadersCompileWithSkia() {
        listOf(
            "MANDELBROT" to Shaders.MANDELBROT,
            "MENU_BACKDROP" to Shaders.MENU_BACKDROP,
            "BLACK_HOLE" to Shaders.BLACK_HOLE,
            "OCEAN" to Shaders.OCEAN,
            "SNOW_GLOBE_XMAS" to Shaders.SNOW_GLOBE_XMAS,
            "SNOW_GLOBE_NEW_YEAR" to Shaders.SNOW_GLOBE_NEW_YEAR,
        ).forEach { (name, source) ->
            runCatching { RuntimeEffect.makeForShader(source) }
                .onFailure { throw AssertionError("$name failed to compile: ${it.message}", it) }
        }
    }
}
