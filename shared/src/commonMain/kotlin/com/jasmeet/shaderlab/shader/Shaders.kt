package com.jasmeet.shaderlab.shader

object Shaders {

    const val HELLO = """
        uniform float2 uResolution;
        uniform float uTime;
        
        half4 main(float2 fragCord){
            float2 uv = fragCord / uResolution;
            float3 col = 0.5 + 0.5 * cos(uTime + uv.xyx + float3(0.0,2.0,4.0));
            return half4(half3(col),1.0);
        }
    """
}