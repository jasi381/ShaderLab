package com.jasmeet.shaderlab

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.jasmeet.shaderlab.shader.AppShader
import com.jasmeet.shaderlab.shader.ShaderCanvas
import com.jasmeet.shaderlab.shader.Shaders

@Composable
@Preview
fun App() {
    val shader = remember { AppShader(Shaders.HELLO) }

    ShaderCanvas(shader, Modifier.fillMaxSize())
}