package com.jasmeet.shaderlab

import com.jasmeet.shaderlab.navigation.ShaderRoute
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ShaderRouteTest {

    @Test
    fun shaderRoutesRoundTripWithJsonSerialization() {
        val routes: List<ShaderRoute> = listOf(
            ShaderRoute.Menu,
            ShaderRoute.Mandelbrot,
            ShaderRoute.InterstellarBlackHole,
        )

        routes.forEach { route ->
            val encoded = Json.encodeToString<ShaderRoute>(route)
            val decoded = Json.decodeFromString<ShaderRoute>(encoded)
            assertEquals(route, decoded)
        }
    }
}
