package com.jasmeet.shaderlab.navigation

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
            // the menu stays put underneath while an experiment comes and goes in its own way
            exitTransition = { fadeOut(tween(200, delayMillis = 350)) },
            popEnterTransition = { fadeIn(tween(260)) },
        ) {
            composable<ShaderRoute.Menu> {
                MenuScreen(onOpen = { navController.navigate(it) { launchSingleTop = true } })
            }

            composable<ShaderRoute.Mandelbrot>( // zooms, always inward
                enterTransition = { fadeIn(tween(350)) + scaleIn(tween(550), initialScale = 0.4f) },
                popExitTransition = { fadeOut(tween(350)) + scaleOut(tween(450), targetScale = 2.5f) },
            ) {
                MandelbrotScreen(
                    onBack = { navController.navigateUp() },
                )
            }

            composable<ShaderRoute.InterstellarBlackHole>( // falls in, and collapses
                enterTransition = { fadeIn(tween(350)) + scaleIn(tween(550), initialScale = 1.8f) },
                popExitTransition = { fadeOut(tween(450, delayMillis = 100)) + scaleOut(tween(550, easing = FastOutLinearInEasing), targetScale = 0f) },
            ) {
                BlackHoleScreen(
                    onBack = { navController.navigateUp() },
                )
            }

            composable<ShaderRoute.Ocean>( // rises and sinks
                enterTransition = { slideInVertically(tween(550)) { it } },
                popExitTransition = { slideOutVertically(tween(450)) { it } },
            ) {
                OceanScreen(
                    onBack = { navController.navigateUp() },
                )
            }

            composable<ShaderRoute.SnowGlobe>( // is picked up, and put aside
                enterTransition = { fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 220f), initialScale = 0.7f) },
                popExitTransition = { fadeOut(tween(400)) + slideOutHorizontally(tween(450)) { -it } },
            ) {
                SnowGlobeScreen(
                    onBack = { navController.navigateUp() },
                )
            }
        }
    }
}
