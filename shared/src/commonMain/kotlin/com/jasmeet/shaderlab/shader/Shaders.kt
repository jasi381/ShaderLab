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

    const val OCEAN = """
    uniform float2 uResolution;
    uniform float uTime;
    uniform float2 uLook;
    uniform float uSun;
    uniform float uSea;

    const float CAM_H = 4.0;
    const float DEPTH = 2.0;
    const float FAR = 700.0;
    const float WIND = 0.25;

    // Sum of travelling waves; returns (height, dh/dx, dh/dz).
    // exp(sin(x) - 1) gives sharp crests and wide flat troughs, and each wave drags the sample
    // point toward its crest so later waves bunch up there. Gradient is analytic (drag ignored),
    // so normals cost one pass instead of three height samples.
    float3 sea(float2 p, int iters) {
        float2 q = p * 0.16;
        float freq = 1.0;
        float amp = 1.0;
        float sum = 0.0;
        float total = 0.0;
        float2 grad = float2(0.0);
        // AGSL sizes programs with loops unrolled, so keep this bound tight
        for (int i = 0; i < 30; i++) {
            if (i >= iters) break;
            // wind-driven sea: long waves follow the wind, short ones spread wider
            float ang = WIND + sin(float(i) * 2.39996) * (0.45 + 0.05 * float(i));
            float2 d = float2(sin(ang), cos(ang));
            // deep water: phase speed grows with wavelength, so omega ~ sqrt(k)
            float x = dot(d, q) * freq + uTime * 1.6 * sqrt(freq);
            float w = exp(sin(x) - 1.0);
            float dw = w * cos(x);
            q -= d * dw * amp * 0.32 * uSea / freq;
            sum += w * amp;
            grad += d * dw * freq * amp;
            total += amp;
            freq *= 1.18;
            amp *= 0.83;
        }
        float s = DEPTH * uSea / total;
        return float3((sum / total - 1.0) * DEPTH * uSea, grad * s * 0.16);
    }

    // Height only, first 5 octaves of sea(); used inside the march loop, where AGSL's
    // unrolled program size would explode with sea()'s longer loop.
    float seaTrace(float2 p) {
        float2 q = p * 0.16;
        float freq = 1.0;
        float amp = 1.0;
        float sum = 0.0;
        float total = 0.0;
        for (int i = 0; i < 5; i++) {
            float ang = WIND + sin(float(i) * 2.39996) * (0.45 + 0.05 * float(i));
            float2 d = float2(sin(ang), cos(ang));
            float x = dot(d, q) * freq + uTime * 1.6 * sqrt(freq);
            float w = exp(sin(x) - 1.0);
            q -= d * w * cos(x) * amp * 0.32 * uSea / freq;
            sum += w * amp;
            total += amp;
            freq *= 1.18;
            amp *= 0.83;
        }
        return (sum / total - 1.0) * DEPTH * uSea;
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

    float stormAmount() {
        return smoothstep(1.25, 1.8, uSea);
    }

    // random strikes: each 2.6 s window may hold one, with a double flicker
    float lightning() {
        float seg = floor(uTime / 2.6);
        float h = hash2(float2(seg, 7.1));
        if (h < 0.45) return 0.0;
        float t = uTime - seg * 2.6 - h * 1.2;
        if (t < 0.0) return 0.0;
        return (exp(-t * 9.0) + 0.7 * exp(-abs(t - 0.18) * 16.0)) * stormAmount();
    }

    float3 bolt(float3 rd) {
        float seg = floor(uTime / 2.6);
        float az = atan(rd.x, rd.z) - (hash2(float2(seg, 3.3)) - 0.5) * 1.4;
        // jagged path: two octaves of noise along the height
        az += (noise2(float2(rd.y * 14.0, seg)) - 0.5) * 0.05 + (noise2(float2(rd.y * 45.0, seg + 9.0)) - 0.5) * 0.015;
        float mask = smoothstep(-0.005, 0.01, rd.y) * (1.0 - smoothstep(0.22, 0.3, rd.y));
        float b = exp(-abs(az) / 0.0012) + 0.25 * exp(-abs(az) / 0.02);
        return float3(0.8, 0.86, 1.0) * b * mask * lightning() * 6.0;
    }

    // screen-space rain streaks in three depth layers, panning when the camera turns
    float rain(float2 p) {
        float r = 0.0;
        for (int i = 0; i < 3; i++) {
            float fi = float(i);
            float sc = 1.0 + fi * 0.7;
            float2 uv = float2((p.x + p.y * 0.18) * 32.0 * sc - uLook.x * 20.0 * sc, p.y * 2.2 * sc + uTime * (5.0 + fi * 1.5));
            float2 cell = floor(uv);
            float2 f = fract(uv);
            float h = hash2(cell + fi * 17.0);
            if (h > 0.55) {
                float x = abs(f.x - (0.2 + 0.6 * fract(h * 13.0)));
                float y = f.y - fract(h * 71.0) * 0.6;
                r += smoothstep(0.07, 0.0, x) * smoothstep(0.0, 0.05, y) * smoothstep(0.4, 0.1, y) / sc;
            }
        }
        return r;
    }

    float3 sunDir() {
        return normalize(float3(0.0, sin(uSun), cos(uSun)));
    }

    // 0 = full day, 1 = sun on the horizon
    float sunsetAmount() {
        // fades faster once the sun has set, so twilight turns blue
        float d = uSun > 0.02 ? uSun - 0.02 : (0.02 - uSun) * 3.0;
        return 1.0 - smoothstep(0.0, 0.32, d);
    }

    float dayAmount() {
        return smoothstep(-0.12, 0.35, uSun);
    }

    // horizon is warm toward the sun and turns pink/violet away from it at dusk
    float3 horizonColor(float3 rd) {
        float day = dayAmount();
        float toSun = 0.5 + 0.5 * dot(normalize(float3(rd.x, 0.0, rd.z)), float3(0.0, 0.0, 1.0));
        float3 c = mix(float3(0.03, 0.035, 0.08), float3(0.42, 0.56, 0.76), day);
        c = mix(c, float3(0.85, 0.62, 0.38), smoothstep(0.05, 0.25, uSun) * (1.0 - smoothstep(0.3, 0.7, uSun)) * 0.6);
        float3 dusk = mix(float3(0.30, 0.10, 0.20), float3(0.95, 0.30, 0.07), toSun * toSun);
        c = mix(c, dusk, sunsetAmount() * 0.9);
        float3 slate = float3(0.16, 0.18, 0.21) * (0.15 + 0.85 * day) + float3(0.5, 0.55, 0.65) * lightning();
        return mix(c, slate, stormAmount() * 0.9);
    }

    float3 sky(float3 rd) {
        float3 sun = sunDir();
        float day = dayAmount();
        float dusk = sunsetAmount();
        float3 zenith = mix(float3(0.006, 0.01, 0.03), float3(0.05, 0.16, 0.48), day);
        zenith = mix(zenith, float3(0.03, 0.035, 0.11), dusk * 0.9);
        float y = max(rd.y, 0.0);
        float3 col = mix(horizonColor(rd), zenith, pow(y, 0.55));
        float mu = max(dot(rd, sun), 0.0);
        float lit = smoothstep(-0.15, 0.05, sun.y);
        col += float3(1.0, 0.40, 0.12) * pow(mu, 28.0) * (0.15 + 0.8 * dusk) * lit;
        col += float3(1.0, 0.72, 0.45) * pow(mu, 200.0) * 0.6 * lit;
        float3 overcast = float3(0.10, 0.11, 0.13) * (0.15 + 0.85 * day) + float3(0.45, 0.5, 0.62) * lightning();
        return mix(col, overcast, stormAmount() * (0.8 + 0.15 * y));
    }

    float3 clouds(float3 rd, float3 col) {
        if (rd.y < 0.01) return col;
        float t = 600.0 / rd.y;
        float2 uv = rd.xz * t * 0.0015 + float2(uTime * 0.004, 0.0);
        float n = 0.0;
        float a = 0.55;
        for (int i = 0; i < 4; i++) {
            n += noise2(uv) * a;
            uv = uv * 2.03 + float2(1.7, 9.2);
            a *= 0.5;
        }
        float cover = smoothstep(0.48 - 0.3 * stormAmount(), 0.85, n) * smoothstep(0.01, 0.12, rd.y);
        float3 sun = sunDir();
        float mu = max(dot(rd, sun), 0.0);
        // dusk clouds: violet away from the sun, glowing orange-pink near it
        float dusk = sunsetAmount();
        float3 dayCloud = mix(float3(0.62, 0.66, 0.74), float3(0.95, 0.95, 0.95), pow(mu, 3.0));
        float3 duskCloud = mix(float3(0.20, 0.09, 0.18), float3(1.0, 0.42, 0.22), pow(mu, 3.0));
        float3 cloud = mix(dayCloud, duskCloud, dusk) * (0.04 + 0.96 * dayAmount() + 0.4 * dusk * smoothstep(-0.06, 0.02, uSun));
        // storm clouds: dark undersides, lit from inside by lightning
        cloud = cloud * (1.0 - 0.6 * stormAmount()) + float3(0.6, 0.65, 0.8) * lightning();
        return mix(col, cloud, cover * 0.8);
    }

    float3 sunColor() {
        return mix(float3(1.0, 0.45, 0.15), float3(1.0, 0.95, 0.88), smoothstep(0.05, 0.6, uSun)) * (1.0 - 0.85 * stormAmount());
    }

    // Lighthouse on a rocky islet near the horizon, built from analytic shapes (no marching).
    const float3 LH = float3(-70.0, 0.0, 260.0);
    const float TOWER_TOP = 32.0;

    float lampOn() {
        return 1.0 - smoothstep(0.03, 0.15, uSun);
    }

    float3 lampPos() {
        return LH + float3(0.0, TOWER_TOP + 2.0, 0.0);
    }

    // vertical cylinder around the lighthouse axis, clipped to [y0, y1]
    float hitCylinder(float3 ro, float3 rd, float r, float y0, float y1) {
        float2 o = ro.xz - LH.xz;
        float2 d = rd.xz;
        float a = dot(d, d);
        float b = dot(o, d);
        float h = b * b - a * (dot(o, o) - r * r);
        if (h < 0.0) return 1e9;
        float t = (-b - sqrt(h)) / a;
        float y = ro.y + rd.y * t;
        return (t > 0.0 && y > y0 && y < y1) ? t : 1e9;
    }

    float hitEllipsoid(float3 ro, float3 rd, float3 c, float3 r) {
        float3 o = (ro - c) / r;
        float3 d = rd / r;
        float a = dot(d, d);
        float b = dot(o, d);
        float h = b * b - a * (dot(o, o) - 1.0);
        if (h < 0.0) return 1e9;
        float t = (-b - sqrt(h)) / a;
        return t > 0.0 ? t : 1e9;
    }

    // returns (t, material): 1 rock, 2 tower, 3 lantern glass, 4 roof
    float2 hitLighthouse(float3 ro, float3 rd) {
        float2 res = float2(hitEllipsoid(ro, rd, LH - float3(0.0, 3.0, 0.0), float3(24.0, 8.0, 15.0)), 1.0);
        float t = hitCylinder(ro, rd, 2.6, 0.0, TOWER_TOP);
        if (t < res.x) res = float2(t, 2.0);
        t = hitCylinder(ro, rd, 2.1, TOWER_TOP, TOWER_TOP + 4.0);
        if (t < res.x) res = float2(t, 3.0);
        t = hitEllipsoid(ro, rd, LH + float3(0.0, TOWER_TOP + 4.0, 0.0), float3(3.0, 2.4, 3.0));
        if (t < res.x) res = float2(t, 4.0);
        return res;
    }

    float3 shadeLighthouse(float3 p, float mat) {
        float3 n;
        float3 albedo;
        if (mat < 1.5) {
            float3 q = (p - (LH - float3(0.0, 3.0, 0.0))) / float3(576.0, 64.0, 225.0);
            n = normalize(q);
            albedo = float3(0.07, 0.065, 0.06) * (0.7 + 0.6 * noise2(p.xz * 0.4 + p.y));
        } else {
            n = normalize(float3(p.x - LH.x, 0.0, p.z - LH.z));
            // classic red and white bands
            albedo = mix(float3(0.80, 0.79, 0.75), float3(0.55, 0.06, 0.05), step(0.5, fract(p.y / 8.0)));
            if (mat > 3.5) { albedo = float3(0.18, 0.04, 0.03); n = normalize(p - lampPos()); }
            if (mat > 2.5 && mat < 3.5) albedo = float3(0.03);
        }
        float3 sun = sunDir();
        float lit = max(dot(n, sun), 0.0) * smoothstep(-0.04, 0.08, uSun);
        float3 ambient = horizonColor(float3(n.x, 0.0, n.z + 0.001)) * 0.35 + float3(0.01, 0.012, 0.02);
        float3 c = albedo * (sunColor() * lit * 1.4 + ambient);
        if (mat > 2.5 && mat < 3.5) c += float3(1.0, 0.85, 0.55) * 3.0 * lampOn();
        return c;
    }

    // glow of the lamp itself plus a rotating double beam scattered in the air
    float3 lampLight(float3 ro, float3 rd, float tMax, float beams) {
        float on = lampOn();
        if (on <= 0.0) return float3(0.0);
        float3 lp = lampPos();
        float3 w = ro - lp;
        float s0 = -dot(w, rd);
        float3 glow = float3(0.0);
        if (s0 > 0.0 && s0 < tMax + 5.0) {
            float dl = length(w + rd * s0) / max(s0, 1.0) * 260.0;
            glow += float3(1.0, 0.85, 0.6) * (exp(-dl * dl * 0.35) * 4.0 + 0.6 / (1.0 + dl * dl * 0.05));
        }
        float a = uTime * 0.9;
        float3 bd = float3(cos(a), 0.0, sin(a));
        float b = dot(rd, bd);
        float den = 1.0 - b * b + 1e-4;
        float d = dot(rd, w);
        float e = dot(bd, w);
        float s = (b * e - d) / den;
        float u = (e - b * d) / den;
        if (s > 0.0 && s < tMax) {
            float dist = length(w + rd * s - bd * u);
            float width = 0.8 + abs(u) * 0.07;
            glow += float3(1.0, 0.88, 0.65) * exp(-dist * dist / (width * width)) * exp(-abs(u) * 0.006) * 0.5 * beams;
        }
        return glow * on * (1.0 - 0.85 * dayAmount());
    }

    half4 main(float2 fragCoord) {
        float minDim = max(min(uResolution.x, uResolution.y), 1.0);
        float2 p = (fragCoord - 0.5 * uResolution) / minDim;
        p.y = -p.y;

        float yaw = uLook.x;
        float pitch = uLook.y;
        float3 fwd = float3(sin(yaw) * cos(pitch), sin(pitch), cos(yaw) * cos(pitch));
        float3 right = normalize(cross(float3(0.0, 1.0, 0.0), fwd));
        float3 up = cross(fwd, right);
        // camera floats on the swell like a small boat
        float3 ro = float3(0.0, CAM_H + seaTrace(float2(0.0, 0.0)) * 0.6, 0.0);
        float3 rd = normalize(fwd + (p.x * right + p.y * up) * 1.1);

        float3 sun = sunDir();
        float3 col;
        float tWater = 1e9;

        float tTop = rd.y < 0.0 ? ro.y / -rd.y : 1e9;
        if (tTop > FAR) {
            col = clouds(rd, sky(rd));
            float disk = smoothstep(0.9993, 0.9997, dot(rd, sun)) * smoothstep(-0.02, 0.01, rd.y);
            col += sunColor() * disk * 12.0 * (1.0 - stormAmount());
            col += bolt(rd);
        } else {
            // march from the wave-top plane down to the wave-bottom plane, then bisect the crossing
            float tBot = min((ro.y + DEPTH * uSea) / -rd.y, FAR * 1.5);
            float t0 = tTop;
            float t1 = tTop;
            float stepLen = (tBot - tTop) / 14.0;
            for (int i = 0; i < 14; i++) {
                t1 = t0 + stepLen;
                float3 q = ro + rd * t1;
                if (q.y < seaTrace(q.xz)) break;
                t0 = t1;
            }
            for (int i = 0; i < 5; i++) {
                float tm = 0.5 * (t0 + t1);
                float3 q = ro + rd * tm;
                if (q.y < seaTrace(q.xz)) t1 = tm; else t0 = tm;
            }
            float t = 0.5 * (t0 + t1);
            tWater = t;
            float3 pos = ro + rd * t;

            // more octaves than the traced surface up close; fewer far away to avoid sparkle noise
            int ni = t < 25.0 ? 26 : (t < 90.0 ? 18 : 10);
            float3 hs = sea(pos.xz, ni);
            float h = hs.x;
            // capillary ripples up close break the sun glint into sparkles instead of one smooth blob
            float2 rp = float2(0.8 * pos.x - 0.6 * pos.z, 0.6 * pos.x + 0.8 * pos.z) * 9.0;
            float2 rip = float2(noise2(rp + uTime * 0.9), noise2(rp.yx - uTime * 0.7)) - 0.5;
            rip *= 0.16 * (1.0 - smoothstep(5.0, 40.0, t));
            float3 n = normalize(float3(-hs.y + rip.x, 1.0, -hs.z + rip.y));
            n = normalize(mix(n, float3(0.0, 1.0, 0.0), smoothstep(0.0, FAR, t) * 0.7));

            float3 refl = reflect(rd, n);
            refl.y = abs(refl.y);
            float fres = 0.02 + 0.98 * pow(1.0 - max(dot(n, -rd), 0.0), 5.0);

            float day = dayAmount();
            float3 deep = mix(float3(0.004, 0.01, 0.02), float3(0.0, 0.07, 0.11), day);
            // light leaking through wave crests that face the sun
            float crest = clamp((h / (DEPTH * uSea)) + 1.0, 0.0, 1.0);
            float back = pow(max(dot(normalize(float3(rd.x, 0.0, rd.z)), float3(sun.x, 0.0, sun.z)), 0.0), 2.0);
            float3 sss = float3(0.05, 0.30, 0.26) * pow(crest, 4.0) * (0.3 + back) * (0.08 + 0.92 * day);
            float3 water = (deep + sss * (1.0 - 0.7 * stormAmount())) * (1.0 - 0.55 * stormAmount());
            // whitecaps on the sharpest crests once the sea gets rough
            // close up the crest noise is too coarse and reads as smudges, so fade it in with distance
            float foam = smoothstep(0.62, 0.8, crest) * stormAmount()
                       * smoothstep(0.4, 0.8, noise2(pos.xz * 3.5 + uTime * 0.4))
                       * smoothstep(8.0, 25.0, t) * (1.0 - smoothstep(60.0, 220.0, t));

            col = mix(water, clouds(refl, sky(refl)), fres);
            float3 foamLight = mix(horizonColor(float3(0.0, 0.0, 1.0)), float3(0.9, 0.92, 0.95), dayAmount()) * (0.15 + 0.85 * dayAmount());
            col = mix(col, foamLight, foam * 0.85);
            float spec = pow(max(dot(refl, sun), 0.0), 1400.0) * smoothstep(-0.03, 0.02, sun.y);
            float sheen = pow(max(dot(refl, sun), 0.0), 60.0) * smoothstep(-0.03, 0.02, sun.y);
            // sun glint obeys Fresnel too: weak looking straight down, strong at grazing angles
            col += sunColor() * (spec * 260.0 * (1.0 - stormAmount()) + sheen * 0.8) * fres;
            // the lamp shimmering on the water at night
            col += lampLight(pos, refl, 1e9, 0.0) * fres * 1.5;

            float fog = 1.0 - exp(-t * (0.004 + 0.006 * stormAmount()));
            col = mix(col, horizonColor(rd), fog * fog);
        }

        float2 lh = hitLighthouse(ro, rd);
        if (lh.x < tWater) {
            col = shadeLighthouse(ro + rd * lh.x, lh.y);
            float fog = 1.0 - exp(-lh.x * 0.004);
            col = mix(col, horizonColor(rd), fog * fog * 0.8);
        }
        col += lampLight(ro, rd, min(tWater, lh.x), 1.0);

        float storm = stormAmount();
        if (storm > 0.0) {
            float3 rainLight = horizonColor(float3(0.0, 0.0, 1.0)) * 0.9 + float3(0.08) + float3(0.6) * lightning();
            col = mix(col, rainLight, clamp(rain(p), 0.0, 1.0) * 0.35 * storm);
        }

        col = (col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14);
        col = pow(clamp(col, 0.0, 1.0), float3(0.4545));
        return half4(half3(col), 1.0);
    }
"""

    // Snow globe: two programs so each stays under AGSL's size limit (see SnowGlobeShaders)
    const val SNOW_GLOBE_XMAS = SnowGlobeShaders.XMAS
    const val SNOW_GLOBE_NEW_YEAR = SnowGlobeShaders.NEW_YEAR
}
