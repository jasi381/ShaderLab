package com.jasmeet.shaderlab

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform