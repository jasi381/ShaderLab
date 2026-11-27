package com.jasmeet.shaderlab.shader

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier

@Composable
fun ShaderCanvas(
    shader: AppShader,
    modifier: Modifier = Modifier,
    animate:Boolean = true,
    uniforms : AppShader.() -> Unit = {}
) {
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animate){
        if(!animate) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true){
            withFrameNanos { now ->
                time += (now - last) / 1_000_000_000f
                last = now
            }
        }
    }


    Canvas(modifier){
        shader.setFloat("uResolution",size.width,size.height)
        shader.setFloat("uTime",time)
        shader.uniforms()
        drawRect(brush = shader.brush())
    }
}