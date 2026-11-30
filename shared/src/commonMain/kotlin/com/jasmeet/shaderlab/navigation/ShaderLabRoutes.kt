package com.jasmeet.shaderlab.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation 2 routes for ShaderLab.
 */
@Serializable
sealed interface ShaderRoute {
    @Serializable
    data object Menu : ShaderRoute

    @Serializable
    data object Mandelbrot : ShaderRoute

    @Serializable
    data object InterstellarBlackHole : ShaderRoute

    @Serializable
    data object Ocean : ShaderRoute

    @Serializable
    data object SnowGlobe : ShaderRoute
}
