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

    const val MANDELBROT = """
    uniform float2 uResolution;
    uniform float uTime;
    uniform float2 uCenter;
    uniform float uScale;
    uniform float uMaxIter;
    uniform float uPalette;
    uniform float uMode;
    uniform float2 uJuliaC;
    uniform float uOrbit;

    float3 cosinePalette(float t, float3 a, float3 b, float3 c, float3 d) {
        return a + b * cos(6.28318 * (c * t + d));
    }

    float3 palette(float t) {
        if (uPalette < 0.5) {
            return cosinePalette(t, float3(0.5, 0.5, 0.5), float3(0.5, 0.5, 0.5), float3(1.0, 1.0, 1.0), float3(0.00, 0.10, 0.20));
        } else if (uPalette < 1.5) {
            return cosinePalette(t, float3(0.50, 0.42, 0.36), float3(0.50, 0.48, 0.44), float3(1.0, 1.0, 1.0), float3(0.00, 0.18, 0.42));
        } else if (uPalette < 2.5) {
            return cosinePalette(t, float3(0.42, 0.50, 0.55), float3(0.45, 0.45, 0.45), float3(1.0, 1.0, 1.0), float3(0.45, 0.18, 0.05));
        } else {
            return cosinePalette(t, float3(0.52, 0.45, 0.58), float3(0.48, 0.45, 0.42), float3(1.0, 1.0, 1.0), float3(0.78, 0.62, 0.38));
        }
    }

    half4 main(float2 fragCoord) {
        float minDim = max(min(uResolution.x, uResolution.y), 1.0);
        float2 p = (fragCoord - 0.5 * uResolution) / minDim;
        float2 pt = uCenter + float2(p.x, -p.y) * uScale;

        float2 jc = uJuliaC;
        if (uOrbit > 0.5) {
            float a = uTime * 0.25;
            jc = 0.7885 * float2(cos(a), sin(a));
        }

        bool julia = uMode > 0.5;
        float2 z = julia ? pt : float2(0.0, 0.0);
        float2 k = julia ? jc : pt;

        float n = 0.0;
        float r2 = 0.0;
        for (int i = 0; i < 1000; i++) {
            if (float(i) >= uMaxIter) break;
            z = float2(z.x * z.x - z.y * z.y, 2.0 * z.x * z.y) + k;
            r2 = dot(z, z);
            if (r2 > 256.0) break;
            n += 1.0;
        }

        if (n >= uMaxIter) return half4(0.02, 0.02, 0.04, 1.0);

        float smoothN = n - log2(log2(r2)) + 4.0;
        float t = smoothN / 64.0 + uTime * 0.04;
        return half4(half3(palette(t)), 1.0);
    }
"""
}