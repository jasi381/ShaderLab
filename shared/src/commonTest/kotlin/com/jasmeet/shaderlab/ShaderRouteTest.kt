package com.jasmeet.shaderlab

import com.jasmeet.shaderlab.navigation.ShaderRoute
import com.jasmeet.shaderlab.shader.Shaders
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShaderRouteTest {

    @Test
    fun shaderRoutesRoundTripWithJsonSerialization() {
        val routes: List<ShaderRoute> = listOf(
            ShaderRoute.Menu,
            ShaderRoute.Mandelbrot,
            ShaderRoute.InterstellarBlackHole,
            ShaderRoute.Ocean,
            ShaderRoute.SnowGlobe,
        )

        routes.forEach { route ->
            val encoded = Json.encodeToString<ShaderRoute>(route)
            val decoded = Json.decodeFromString<ShaderRoute>(encoded)
            assertEquals(route, decoded)
        }
    }

    @Test
    fun shadersDeclareRequiredUniformsAndEntrypoint() {
        listOf(Shaders.MANDELBROT, Shaders.MENU_BACKDROP, Shaders.BLACK_HOLE, Shaders.OCEAN, Shaders.SNOW_GLOBE_XMAS, Shaders.SNOW_GLOBE_NEW_YEAR).forEach { source ->
            assertTrue(source.contains("uniform float2 uResolution;"))
            assertTrue(source.contains("uniform float uTime;"))
            assertTrue(source.contains("half4 main(float2 fragCoord)"))
        }
    }
}
