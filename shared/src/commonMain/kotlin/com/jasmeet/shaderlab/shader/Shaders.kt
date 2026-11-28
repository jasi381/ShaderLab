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

    const val BLACK_HOLE = """
    uniform float2 uResolution;
    uniform float uTime;
    uniform float2 uAngles;
    uniform float uDist;
    uniform float uStepScale;

    const float R_IN = 3.0;
    const float R_OUT = 10.0;

    float hash3(float3 p) {
        p = fract(p * 0.3183099 + 0.1);
        p *= 17.0;
        return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
    }

    float hash2(float2 p) {
        return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453);
    }

    float noise2(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        float2 u = f * f * (3.0 - 2.0 * f);
        return mix(mix(hash2(i), hash2(i + float2(1.0, 0.0)), u.x),
                   mix(hash2(i + float2(0.0, 1.0)), hash2(i + float2(1.0, 1.0)), u.x), u.y);
    }

    float3 stars(float3 dir) {
        float3 p = dir * 160.0;
        float3 cell = floor(p);
        float h = hash3(cell);
        float b = 0.0;
        if (h > 0.992) {
            float d = length(p - (cell + 0.5));
            b = smoothstep(0.5, 0.0, d) * (h - 0.992) / 0.008;
        }
        return float3(b * 0.3) + float3(0.0012, 0.002, 0.0035);
    }

    float diskOpacity(float r) {
        float t = clamp((r - R_IN) / (R_OUT - R_IN), 0.0, 1.0);
        return smoothstep(0.0, 0.03, t) * (1.0 - smoothstep(0.45, 1.0, t)) * 0.97;
    }

    float3 diskColor(float3 hit) {
        float r = length(hit.xz);
        float t = clamp((r - R_IN) / (R_OUT - R_IN), 0.0, 1.0);
        float a = atan(hit.z, hit.x) + uTime * 3.0 * pow(r, -1.5);
        float2 q = float2(cos(a), sin(a));
        // Interstellar look: fine concentric bands, gently warped so they don't read as perfect circles
        float wob = noise2(float2(r * 3.0, 0.0) + q * 2.0);
        // low frequencies only: higher ones alias into moire where the disk is seen edge-on
        float bands = 0.62 + 0.24 * sin(r * 21.0 + wob * 5.0) + 0.14 * sin(r * 8.0 + wob * 2.0);
        float streak = noise2(float2(r * 19.0, 5.0) + q * 8.0);
        float inner = smoothstep(0.0, 0.03, t);
        float outer = 1.0 - smoothstep(0.45, 1.0, t);
        float heat = pow(1.0 - t, 2.5);
        float intensity = inner * outer * (0.45 + 2.0 * heat) * bands * (0.75 + 0.5 * streak);
        float3 c = mix(float3(0.9, 0.38, 0.10), float3(1.0, 0.62, 0.28), smoothstep(0.0, 0.5, heat));
        c = mix(c, float3(1.0, 0.86, 0.66), smoothstep(0.5, 1.0, heat));
        return c * intensity;
    }

    half4 main(float2 fragCoord) {
        float minDim = max(min(uResolution.x, uResolution.y), 1.0);
        float2 p = (fragCoord - 0.5 * uResolution) / minDim;
        p.y = -p.y;

        float halfSpanX = 0.5 * uResolution.x / minDim;
        float fov = max(1.2, 1.15 / max(halfSpanX, 0.5));

        float yaw = uAngles.x;
        float pitch = uAngles.y;
        float3 camPos = uDist * float3(sin(yaw) * cos(pitch), sin(pitch), -cos(yaw) * cos(pitch));
        float3 fwd = normalize(-camPos);
        float3 right = normalize(cross(float3(0.0, 1.0, 0.0), fwd));
        float3 up = cross(fwd, right);
        float3 rd = normalize(fwd + (p.x * right + p.y * up) * fov);

        float3 pos = camPos;
        float3 vel = rd;
        float3 hv = cross(pos, vel);
        float h2 = dot(hv, hv);

        float3 col = float3(0.0);
        float alpha = 0.0;
        float glow = 0.0;
        float minR = 1e9;
        bool captured = false;

        float3 hit0 = float3(0.0);
        float3 hit1 = float3(0.0);
        float3 hit2 = float3(0.0);
        float w0 = 0.0;
        float w1 = 0.0;
        float w2 = 0.0;
        int hits = 0;

        for (int i = 0; i < 240; i++) {
            float r = length(pos);
            minR = min(minR, r);
            if (r < 1.0) { captured = true; break; }
            if (r > uDist * 1.5 && dot(pos, vel) > 0.0) break;
            if (alpha > 0.99) break;

            float dt = clamp(uStepScale * r, 0.02, 1.0);
            vel += -1.5 * h2 * pos / (r * r * r * r * r) * dt;
            float3 next = pos + vel * dt;

            float rr = length(pos.xz);
            float haze = exp(-abs(pos.y) * 5.0)
                        * smoothstep(R_IN - 0.5, R_IN + 0.8, rr)
                        * exp(-max(rr - R_IN, 0.0) * 0.45)
                        * (1.0 - smoothstep(R_OUT * 0.5, R_OUT, rr));
            glow += (1.0 - alpha) * haze * dt;

            if (pos.y * next.y < 0.0) {
                float k = pos.y / (pos.y - next.y);
                float3 hit = mix(pos, next, k);
                float hr = length(hit.xz);
                if (hr > R_IN && hr < R_OUT) {
                    float w = (1.0 - alpha) * diskOpacity(hr);
                    if (hits == 0) { hit0 = hit; w0 = w; }
                    else if (hits == 1) { hit1 = hit; w1 = w; }
                    else if (hits == 2) { hit2 = hit; w2 = w; }
                    hits++;
                    alpha += w;
                }
            }
            pos = next;
        }

        if (w0 > 0.0) col += diskColor(hit0) * w0;
        if (w1 > 0.0) col += diskColor(hit1) * w1;
        if (w2 > 0.0) col += diskColor(hit2) * w2;

        if (captured) glow *= 0.35;
        else {
            col += (1.0 - alpha) * stars(normalize(vel));
            // rays that skimmed the photon sphere (r = 1.5) form the thin bright ring around the shadow
            float ring = (minR - 1.5) * 9.0;
            col += exp(-ring * ring) * (1.0 - alpha) * float3(1.0, 0.78, 0.55) * 0.35;
        }
        col += glow * float3(1.0, 0.5, 0.25) * 0.05;

        col = 1.0 - exp(-col * 1.8);
        col = pow(max(col, float3(0.0)), float3(0.4545));
        return half4(half3(col), 1.0);
    }
"""
}