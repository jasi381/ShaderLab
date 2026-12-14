package com.jasmeet.shaderlab.shader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer

@Composable
fun ShaderCanvas(
    shader: AppShader,
    modifier: Modifier = Modifier,
    animate:Boolean = true,
    renderScale: Float = 1f,
    onFrame: (time: Float) -> Unit = {},
    uniforms : AppShader.() -> Unit = {}
) {
    var time by remember { mutableFloatStateOf(0f) }
    val currentOnFrame by rememberUpdatedState(onFrame)

    LaunchedEffect(animate){
        if(!animate) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true){
            withFrameNanos { now ->
                time += (now - last) / 1_000_000_000f
                last = now
                currentOnFrame(time)
            }
        }
    }


    Box(modifier) {
        // own offscreen layer: shader pixels are cached and only re-rendered when uniforms change,
        // not every time sibling UI (HUD sheets) animates.
        // renderScale < 1 renders fewer pixels into the layer, then stretches it to full size.
        Canvas(
            Modifier
                .fillMaxSize(renderScale)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = 1f / renderScale
                    scaleY = 1f / renderScale
                }
        ) {
            shader.setFloat("uResolution",size.width,size.height)
            shader.setFloat("uTime",time)
            shader.uniforms()
            drawRect(brush = shader.brush())
        }
    }
}