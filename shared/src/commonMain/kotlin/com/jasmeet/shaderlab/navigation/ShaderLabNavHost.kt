package com.jasmeet.shaderlab.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jasmeet.shaderlab.blackhole.BlackHoleScreen
import com.jasmeet.shaderlab.mandelbrot.MandelbrotScreen
import com.jasmeet.shaderlab.menu.MenuScreen
import com.jasmeet.shaderlab.ocean.OceanScreen
import com.jasmeet.shaderlab.snowglobe.SnowGlobeScreen
import com.jasmeet.shaderlab.ui.SpaceBackground

/**
 * Top-level Navigation 2 graph connecting ShaderLab destinations.
 */
@Composable
fun ShaderLabNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceBackground),
    ) {
        NavHost(
            navController = navController,
            startDestination = ShaderRoute.Menu,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(tween(280)) + scaleIn(initialScale = 0.98f, animationSpec = tween(280))
            },
            exitTransition = {
                fadeOut(tween(220))
            },
            popEnterTransition = {
                fadeIn(tween(260))
            },
            popExitTransition = {
                fadeOut(tween(220)) + scaleOut(targetScale = 0.98f, animationSpec = tween(220))
            },
        ) {
            composable<ShaderRoute.Menu> {
                MenuScreen(
                    onOpenMandelbrot = {
                        navController.navigate(ShaderRoute.Mandelbrot) {
                            launchSingleTop = true
                        }
                    },
                    onOpenBlackHole = {
                        navController.navigate(ShaderRoute.InterstellarBlackHole) {
                            launchSingleTop = true
                        }
                    },
                    onOpenOcean = {
                        navController.navigate(ShaderRoute.Ocean) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSnowGlobe = {
                        navController.navigate(ShaderRoute.SnowGlobe) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<ShaderRoute.Mandelbrot> {
                MandelbrotScreen(
                    onBack = { navController.navigateUp() },
                )
            }

            composable<ShaderRoute.InterstellarBlackHole> {
                BlackHoleScreen(
                    onBack = { navController.navigateUp() },
                )
            }

            composable<ShaderRoute.Ocean> {
                OceanScreen(
                    onBack = { navController.navigateUp() },
                )
            }

            composable<ShaderRoute.SnowGlobe> {
                SnowGlobeScreen(
                    onBack = { navController.navigateUp() },
                )
            }
        }
    }
}
