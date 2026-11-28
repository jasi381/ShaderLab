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

    const val MENU_BACKDROP = """
    uniform float2 uResolution;
    uniform float uTime;

    float metalHeight(float2 p, float t) {
        float2 q = float2(
            p.x * 1.35 + 0.34 * sin(p.y * 1.55 + t * 0.55),
            p.y * 1.35 + 0.34 * cos(p.x * 1.45 - t * 0.45)
        );
        float h = 0.55 * sin(q.x * 2.1 + q.y * 1.35 + t * 0.38);
        h += 0.30 * cos(q.x * 3.3 - q.y * 2.7 - t * 0.32);
        h += 0.14 * sin((q.x + q.y) * 5.0 + t * 0.48);
        float brush = sin((p.x * 0.85 - p.y * 0.52) * 56.0 + h * 2.6) * 0.015;
        return h + brush;
    }

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * uResolution) / max(min(uResolution.x, uResolution.y), 1.0);
        float t = uTime * 0.38;

        float eps = 0.014;
        float h0 = metalHeight(uv, t);
        float hx = metalHeight(uv + float2(eps, 0.0), t);
        float hy = metalHeight(uv + float2(0.0, eps), t);

        float3 normal = normalize(float3(
            (h0 - hx) / eps * 0.20,
            (h0 - hy) / eps * 0.20,
            1.0
        ));
        float3 viewDir = normalize(float3(-uv * 0.28, 1.0));
        float3 refl = reflect(-viewDir, normal);

        // Dark anodized titanium / obsidian chrome base
        float3 base = float3(0.022, 0.027, 0.039);
        float3 steel = float3(0.11, 0.14, 0.20);
        float3 neonCyan = float3(0.00, 0.96, 0.83);
        float3 electricBlue = float3(0.08, 0.65, 0.95);
        float3 warmAmber = float3(0.98, 0.75, 0.16);

        // Studio environment strip reflections on curved metal
        float envBand = smoothstep(-0.15, 0.85, sin(refl.x * 3.8 + refl.y * 2.6 + t * 0.25));
        float fresnel = pow(max(1.0 - max(dot(normal, viewDir), 0.0), 0.0001), 3.0);

        float3 lCyan = normalize(float3(-0.62, 0.58, 0.52));
        float3 lSteel = normalize(float3(0.10, 0.84, 0.53));
        float3 lAmber = normalize(float3(0.74, -0.46, 0.49));

        float3 hCyan = normalize(lCyan + viewDir);
        float3 hSteel = normalize(lSteel + viewDir);
        float3 hAmber = normalize(lAmber + viewDir);

        float specCyan = pow(max(dot(normal, hCyan), 0.0001), 36.0);
        float sheenCyan = pow(max(dot(normal, hCyan), 0.0001), 8.0);
        float specSteel = pow(max(dot(normal, hSteel), 0.0001), 24.0);
        float specAmber = pow(max(dot(normal, hAmber), 0.0001), 30.0);

        float3 col = base;
        col += steel * (0.28 * envBand + 0.34 * fresnel + 0.35 * specSteel);
        col += electricBlue * (0.10 * sheenCyan + 0.12 * envBand * fresnel);
        col += neonCyan * (0.20 * specCyan + 0.055 * sheenCyan);
        col += warmAmber * (0.11 * specAmber);

        // Soft edge vignette so foreground glass cards and white type stay crisp
        float vignette = 1.0 / (1.0 + dot(uv, uv) * 0.72);
        col = mix(base * 0.85, col, 0.42 + 0.58 * vignette);

        return half4(half3(col), 1.0);
    }
"""
}