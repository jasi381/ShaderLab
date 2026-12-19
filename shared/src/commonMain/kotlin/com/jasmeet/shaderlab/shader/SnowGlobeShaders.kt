package com.jasmeet.shaderlab.shader

/**
 * Snow globe shader, built as two programs (Christmas and New Year) that share most of their code.
 * Splitting them keeps each one under AGSL's program size limit, which counts loops unrolled.
 *
 * Uniforms: uResolution, uTime, uYaw (drag), uShake (0..1, decays), uTextOn, uOut (1 hides
 * Santa's sleigh while Canvas flies it outside the glass), uHide (1 fills the glass with a blizzard,
 * lower values let the scene through in patches), and the child shader
 * uText: a 4096x256 image of the greeting (white letters on black) that is embossed around the base.
 */
internal object SnowGlobeShaders {

    private const val HEAD_XMAS = """
    const float TH = 0.0;
    const bool NY = false;
"""

    private const val HEAD_NY = """
    const float TH = 1.0;
    const bool NY = true;
"""

    private const val COMMON = """
    uniform float2 uResolution;
    uniform float uTime;
    uniform float uYaw;
    uniform float uShake;
    uniform float uTextOn;
    uniform float uOut;
    uniform float uHide;
    uniform shader uText;

    float h1(float n) { return fract(sin(n) * 43758.5453); }
    float h2(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }
    float h3(float3 p) { return fract(sin(dot(p, float3(127.1, 311.7, 74.7))) * 43758.5453); }
    float n2(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        return mix(mix(h2(i), h2(i + float2(1.0, 0.0)), f.x),
                   mix(h2(i + float2(0.0, 1.0)), h2(i + float2(1.0, 1.0)), f.x), f.y);
    }

    float sdBox(float3 p, float3 b) {
        float3 q = abs(p) - b;
        return length(max(q, 0.0)) + min(max(q.x, max(q.y, q.z)), 0.0);
    }
    // base radius r at y = 0, apex at y = h
    float sdCone(float3 p, float h, float r) {
        float2 q = float2(length(p.xz), p.y);
        return max(dot(float2(q.x, q.y - h), normalize(float2(h, r))), -q.y);
    }
    float sdCyl(float3 p, float r, float h) {
        float2 d = abs(float2(length(p.xz), p.y)) - float2(r, h);
        return min(max(d.x, d.y), 0.0) + length(max(d, 0.0));
    }
    float sdTorus(float3 p, float2 t) {
        float2 q = float2(length(p.xz) - t.x, p.y);
        return length(q) - t.y;
    }
    float ell(float3 p, float3 r) { return (length(p / r) - 1.0) * min(r.x, min(r.y, r.z)); }
    float2 U(float2 a, float d, float m) { return d < a.x ? float2(d, m) : a; }

    // the room around the globe: warm walls (Christmas) or navy (New Year), a window and fairy-light bokeh
    float3 env(float3 d) {
        float y = clamp(d.y * 0.8 + 0.4, 0.0, 1.0);
        float3 c = mix(mix(float3(0.11, 0.04, 0.03), float3(0.025, 0.01, 0.01), y),
                       mix(float3(0.03, 0.04, 0.12), float3(0.006, 0.008, 0.03), y), TH);
        float3 wd = normalize(float3(-0.6, 0.55, 0.6));
        c += mix(float3(1.0, 0.86, 0.66), float3(0.72, 0.8, 1.0), TH) * smoothstep(0.93, 0.975, dot(d, wd)) * 1.6;
        // fairy-light bokeh: at most one light per direction cell, so no loop (env is called often)
        float2 bp = float2(atan(d.z, d.x) * 2.6, d.y * 5.0);
        float2 cell = floor(bp);
        float hb = h2(cell);
        float2 off = float2(h2(cell + 3.1), h2(cell + 5.7)) - 0.5;
        float s = smoothstep(0.2, 0.1, length(fract(bp) - 0.5 - off * 0.45)) * step(0.55, hb) * step(-0.02, d.y);
        float k = floor(hb * 9.0);
        float km = k - 3.0 * floor(k / 3.0);
        float3 xc = km < 1.0 ? float3(1.0, 0.55, 0.18) : (km < 2.0 ? float3(1.0, 0.22, 0.12) : float3(0.45, 1.0, 0.45));
        float3 nc = km < 1.0 ? float3(1.0, 0.8, 0.45) : (km < 2.0 ? float3(1.0, 0.92, 0.78) : float3(0.9, 0.7, 0.4));
        c += mix(xc, nc, TH) * s * 0.9;
        return c;
    }

    // snow (or settled glitter) inside the globe
    float ground(float3 p) {
        float2 tp = p.xz - float2(-0.3, 0.08);
        return max(p.y + 0.42 - 0.025 * sin(p.x * 6.0) * sin(p.z * 5.0) - 0.05 * exp(-dot(tp, tp) * 8.0),
                   length(p) - 0.965);
    }

    // champagne flute i in its own frame, leaning toward the other so the rims touch
    float3 fluteP(float3 p, float i) {
        float3 g = p - float3(0.1 + i * 0.17, -0.42, 0.33 - i * 0.03);
        float a = (1.0 - 2.0 * i) * 0.2;
        float c = cos(a);
        float s = sin(a);
        return float3(c * g.x - s * g.y, s * g.x + c * g.y, g.z);
    }
"""

    // Christmas: cabin, decorated tree, pines, presents, and Santa's sleigh circling above
    private const val SCENE_XMAS = """
    // Santa, sleigh and four reindeer; x = direction of travel, y = up
    float2 sleigh(float3 q, float2 r) {
        r = U(r, sdBox(q, float3(0.075, 0.028, 0.045)) - 0.01, 12.0);
        r = U(r, sdBox(q - float3(-0.058, 0.045, 0.0), float3(0.018, 0.03, 0.045)) - 0.008, 12.0);
        r = U(r, sdBox(q - float3(0.0, 0.04, 0.0), float3(0.08, 0.004, 0.05)), 13.0);
        r = U(r, sdBox(float3(q.x, q.y + 0.05, abs(q.z) - 0.038), float3(0.1, 0.005, 0.005)), 13.0);
        float3 s = q - float3(-0.01, 0.06, 0.0);
        r = U(r, length(s) - 0.04, 12.0);
        r = U(r, length(s - float3(0.0, 0.052, 0.0)) - 0.022, 14.0);
        r = U(r, length(s - float3(0.016, 0.04, 0.0)) - 0.019, 15.0);
        r = U(r, sdCone(s - float3(0.0, 0.064, 0.0), 0.05, 0.021), 12.0);
        r = U(r, length(s - float3(-0.012, 0.112, 0.0)) - 0.009, 15.0);
        r = U(r, length(q - float3(-0.065, 0.06, 0.0)) - 0.03, 19.0);
        // two rows of reindeer; each row is one deer mirrored across z
        for (int i = 0; i < 2; i++) {
            float fi = float(i);
            float3 d = float3(q.x - 0.18 - fi * 0.1, q.y - 0.035 - 0.008 * sin(uTime * 7.0 + fi), abs(q.z) - 0.035);
            r = U(r, ell(d, float3(0.034, 0.016, 0.015)), 16.0);
            r = U(r, length(d - float3(0.034, 0.022, 0.0)) - 0.012, 16.0);
            float gal = 0.01 * sin(uTime * 9.0 + fi * 1.7);
            r = U(r, sdBox(float3(abs(d.x) - 0.02 + gal * sign(d.x), d.y + 0.026, abs(d.z) - 0.007), float3(0.0035, 0.018, 0.0035)), 16.0);
            r = U(r, sdBox(float3(d.x - 0.03, d.y - 0.044, abs(d.z) - 0.008), float3(0.003, 0.013, 0.003)), 17.0);
        }
        // Rudolph's nose, front right
        r = U(r, length(q - float3(0.327, 0.055, 0.035)) - 0.0065, 18.0);
        return r;
    }

    float2 scene(float3 p) {
        float2 r = float2(ground(p), 1.0);
        float3 q = p - float3(-0.3, -0.38, 0.08);
        float t = sdCone(q, 0.30, 0.25);
        t = min(t, sdCone(q - float3(0.0, 0.15, 0.0), 0.26, 0.19));
        t = min(t, sdCone(q - float3(0.0, 0.29, 0.0), 0.22, 0.13));
        r = U(r, t, 4.0);
        r = U(r, sdCyl(q + float3(0.0, 0.02, 0.0), 0.035, 0.05), 5.0);
        r = U(r, length(q - float3(0.0, 0.53, 0.0)) - 0.032, 6.0);
        float3 c = p - float3(0.25, -0.3, -0.1);
        r = U(r, sdBox(c, float3(0.17, 0.12, 0.14)) - 0.005, 2.0);
        float3 rf = c - float3(0.0, 0.12, 0.0);
        r = U(r, max(abs(rf.z) - 0.17, max(abs(rf.x) * 0.8 + rf.y - 0.15, -rf.y)) - 0.008, 3.0);
        r = U(r, sdBox(c - float3(0.09, 0.2, -0.06), float3(0.03, 0.07, 0.03)), 7.0);
        r = U(r, sdCone(p - float3(0.0, -0.4, -0.52), 0.32, 0.12), 4.0);
        r = U(r, sdCone(p - float3(0.55, -0.4, 0.3), 0.26, 0.1), 4.0);
        r = U(r, sdCone(p - float3(-0.56, -0.4, -0.35), 0.3, 0.11), 4.0);
        r = U(r, sdBox(p - float3(-0.15, -0.39, 0.22), float3(0.03, 0.025, 0.03)), 20.0);
        r = U(r, sdBox(p - float3(-0.43, -0.395, 0.25), float3(0.025, 0.02, 0.025)), 21.0);
        r = U(r, sdBox(p - float3(-0.2, -0.395, -0.1), float3(0.022, 0.022, 0.022)), 22.0);
        float ang = uTime * 0.45;
        float3 rel = p - float3(cos(ang) * 0.42, 0.2 + 0.04 * sin(uTime * 1.3), sin(ang) * 0.42);
        if (uOut > 0.5) { return r; }
        if (dot(rel, rel) < 0.25) {
            float3 fw = float3(-sin(ang), 0.0, cos(ang));
            float3 sd = float3(cos(ang), 0.0, sin(ang));
            float2 s = sleigh(float3(dot(rel, fw), rel.y, dot(rel, sd)) / 1.3, float2(1000.0, 0.0));
            r = U(r, s.x * 1.3, s.y);
        } else {
            r.x = min(r.x, length(rel) - 0.45);
        }
        return r;
    }

    // rough bounds of every object: cheap, and never farther than the real surface
    float sceneLite(float3 p) {
        float d = ground(p);
        d = min(d, sdCone(p - float3(-0.3, -0.44, 0.08), 0.66, 0.27));
        d = min(d, sdBox(p - float3(0.25, -0.24, -0.1), float3(0.19, 0.22, 0.17)));
        d = min(d, sdCone(p - float3(0.0, -0.4, -0.52), 0.32, 0.12));
        d = min(d, sdCone(p - float3(0.55, -0.4, 0.3), 0.26, 0.1));
        d = min(d, sdCone(p - float3(-0.56, -0.4, -0.35), 0.3, 0.11));
        d = min(d, sdBox(p - float3(-0.29, -0.39, 0.075), float3(0.17, 0.04, 0.2)));
        float ang = uTime * 0.45;
        if (uOut > 0.5) { return d; }
        d = min(d, length(p - float3(cos(ang) * 0.42, 0.2 + 0.04 * sin(uTime * 1.3), sin(ang) * 0.42)) - 0.46);
        return d;
    }
"""

    // New Year: gold clock about to strike twelve, two flutes clinking, a bottle, settled gold glitter
    private const val SCENE_NY = """
    float2 scene(float3 p) {
        float2 r = float2(ground(p), 33.0);
        float3 c = p - float3(0.0, -0.02, -0.08);
        float3 cz = float3(c.x, c.z, c.y);
        r = U(r, sdCyl(cz, 0.26, 0.03), 30.0);
        r = U(r, sdTorus(cz, float2(0.26, 0.028)), 13.0);
        r = U(r, length(c - float3(0.0, 0.3, 0.0)) - 0.026, 13.0);
        r = U(r, sdTorus(float3(c.x, c.z, c.y - 0.345), float2(0.022, 0.006)), 13.0);
        r = U(r, sdCyl(p - float3(0.0, -0.33, -0.08), 0.026, 0.06), 13.0);
        r = U(r, sdCyl(p - float3(0.0, -0.4, -0.08), 0.1, 0.018) - 0.005, 13.0);
        float3 fb = p - float3(0.18, -0.24, 0.32);
        if (dot(fb, fb) < 0.1) {
            for (int i = 0; i < 2; i++) {
                float3 g = fluteP(p, float(i)) / 1.6;
                float f = sdCyl(g - float3(0.0, 0.003, 0.0), 0.026, 0.003);
                f = min(f, sdCyl(g - float3(0.0, 0.045, 0.0), 0.0042, 0.042));
                f = min(f, max(ell(g - float3(0.0, 0.15, 0.0), float3(0.03, 0.07, 0.03)), g.y - 0.205));
                r = U(r, f * 1.6, 31.0);
            }
        } else {
            r.x = min(r.x, length(fb) - 0.28);
        }
        float3 bq = (p - float3(-0.3, -0.42, 0.2)) / 1.3;
        if (dot(bq, bq) < 0.09) {
            float bot = sdCyl(bq - float3(0.0, 0.08, 0.0), 0.04, 0.08) - 0.006;
            bot = min(bot, ell(bq - float3(0.0, 0.16, 0.0), float3(0.045, 0.04, 0.045)));
            bot = min(bot, sdCyl(bq - float3(0.0, 0.215, 0.0), 0.015, 0.045));
            float2 cr = U(float2(bot, 24.0), sdCyl(bq - float3(0.0, 0.255, 0.0), 0.0175, 0.03), 13.0);
            r = U(r, cr.x * 1.3, cr.y);
        } else {
            r.x = min(r.x, length(bq) * 1.3 - 0.34);
        }
        return r;
    }

    // rough bounds of every object: cheap, and never farther than the real surface
    float sceneLite(float3 p) {
        float d = ground(p);
        d = min(d, sdBox(p - float3(0.0, 0.0, -0.08), float3(0.29, 0.43, 0.06)));
        d = min(d, sdCyl(p - float3(0.0, -0.4, -0.08), 0.11, 0.03));
        d = min(d, length(p - float3(0.18, -0.24, 0.32)) - 0.28);
        d = min(d, length(p - float3(-0.3, -0.24, 0.2)) - 0.22);
        return d;
    }
"""

    private const val RENDER = """
    float3 nrm(float3 p) {
        float2 e = float2(0.0015, -0.0015);
        return normalize(e.xyy * scene(p + e.xyy).x + e.yyx * scene(p + e.yyx).x +
                         e.yxy * scene(p + e.yxy).x + e.xxx * scene(p + e.xxx).x);
    }

    float3 shadeIn(float3 p, float m) {
        float3 n = nrm(p);
        float3 L = normalize(float3(-0.5, 0.75, 0.45));
        float dif = clamp(dot(n, L), 0.0, 1.0);
        float ao = clamp(scene(p + n * 0.05).x / 0.05, 0.0, 1.0) * 0.5 + 0.5;
        float3 alb = float3(0.92, 0.95, 1.0);
        float3 em = float3(0.0);
        if (m < 1.5) {
            alb = float3(0.9, 0.93, 1.0) * (0.92 + 0.08 * n2(p.xz * 30.0));
        } else if (m < 2.5) {
            float3 c = p - float3(0.25, -0.3, -0.1);
            alb = float3(0.4, 0.2, 0.1) * (0.78 + 0.22 * sin(c.y * 95.0));
            float2 w = abs(c.z) > 0.13 ? c.xy : c.zy;
            if (abs(abs(w.x) - 0.08) < 0.034 && abs(w.y) < 0.042) {
                alb = float3(0.0);
                em = float3(1.0, 0.6, 0.24) * (1.7 + 0.3 * sin(uTime * 2.0 + c.x * 9.0));
            }
        } else if (m < 3.5) {
            alb = mix(float3(0.45, 0.13, 0.09), float3(0.95, 0.97, 1.0), smoothstep(0.1, 0.45, n.y));
        } else if (m < 4.5) {
            alb = float3(0.04, 0.2, 0.11) * (0.75 + 0.5 * n2(p.xz * 45.0 + p.y * 35.0));
            alb = mix(alb, float3(0.9, 0.95, 1.0), smoothstep(0.7, 0.95, n.y) * 0.5);
            float3 g = p * 30.0;
            float hh = h3(floor(g));
            if (hh > 0.78) {
                float3 lc = 0.55 + 0.45 * cos(6.2831 * (hh * 7.0 + float3(0.0, 0.33, 0.67)));
                float tw = 0.5 + 0.5 * sin(uTime * 2.6 + hh * 40.0);
                em += lc * smoothstep(0.5, 0.1, length(fract(g) - 0.5)) * (2.0 + 3.5 * tw);
            }
        } else if (m < 5.5) {
            alb = float3(0.25, 0.13, 0.06);
        } else if (m < 6.5) {
            alb = float3(0.0);
            em = float3(1.0, 0.78, 0.3) * (3.0 + sin(uTime * 3.0));
        } else if (m < 7.5) {
            alb = float3(0.45, 0.17, 0.11);
        } else if (m < 12.5) {
            alb = float3(0.78, 0.04, 0.04);
        } else if (m < 13.5) {
            alb = float3(0.95, 0.72, 0.3);
        } else if (m < 14.5) {
            alb = float3(0.98, 0.74, 0.62);
        } else if (m < 15.5) {
            alb = float3(0.98);
        } else if (m < 16.5) {
            alb = float3(0.42, 0.25, 0.13);
        } else if (m < 17.5) {
            alb = float3(0.88, 0.8, 0.62);
        } else if (m < 18.5) {
            alb = float3(0.0);
            em = float3(1.0, 0.08, 0.04) * (3.0 + 1.5 * sin(uTime * 5.0));
        } else if (m < 19.5) {
            alb = float3(0.5, 0.34, 0.18);
        } else if (m < 22.5) {
            float3 c = m < 20.5 ? float3(-0.15, -0.39, 0.22) : (m < 21.5 ? float3(-0.43, -0.395, 0.25) : float3(-0.2, -0.395, -0.1));
            float3 lp = p - c;
            alb = m < 20.5 ? float3(0.75, 0.05, 0.07) : (m < 21.5 ? float3(0.05, 0.42, 0.2) : float3(0.15, 0.25, 0.75));
            if (abs(lp.x) < 0.006 || abs(lp.z) < 0.006) { alb = float3(0.95, 0.75, 0.3); }
        } else if (m < 24.5) {
            float3 bq = (p - float3(-0.3, -0.42, 0.2)) / 1.3;
            alb = float3(0.015, 0.07, 0.04);
            if (bq.y > 0.04 && bq.y < 0.11) {
                alb = abs(bq.y - 0.075) > 0.03 ? float3(0.85, 0.65, 0.3) : float3(0.92, 0.87, 0.74);
            }
        } else if (m < 30.5) {
            // clock face: hour marks, gold rings, hands creeping clockwise to midnight
            float3 c = p - float3(0.0, -0.02, -0.08);
            float2 f = c.xy;
            float rr = length(f);
            alb = float3(0.94, 0.91, 0.84);
            if (abs(c.z) < 0.027 || c.z < 0.0) {
                alb = float3(0.85, 0.65, 0.32);
            } else {
                float an = atan(f.x, f.y);
                float k = an / 0.5236;
                float ki = floor(k + 0.5);
                float major = step(abs(mod(ki, 3.0)), 0.01);
                if (rr > 0.195 - 0.015 * major && rr < 0.235 && abs(k - ki) * 0.5236 * rr < 0.004 + 0.003 * major) {
                    alb = float3(0.07, 0.06, 0.05);
                }
                if (abs(rr - 0.17) < 0.0018 || abs(rr - 0.243) < 0.0025) { alb = float3(0.78, 0.58, 0.26); }
                float prog = fract(uTime / 14.0);
                float go = smoothstep(0.0, 0.92, prog);
                float mA = -0.2 * (1.0 - go);
                float hA = -0.03 * (1.0 - go);
                float sA = uTime * 1.1;
                float2 dm = float2(sin(mA), cos(mA));
                float2 dh = float2(sin(hA), cos(hA));
                float2 ds = float2(sin(sA), cos(sA));
                if (length(f - dm * clamp(dot(f, dm), 0.0, 0.2)) < 0.0045) { alb = float3(0.05); }
                if (length(f - dh * clamp(dot(f, dh), 0.0, 0.13)) < 0.008) { alb = float3(0.05); }
                if (length(f - ds * clamp(dot(f, ds), -0.03, 0.21)) < 0.0016) { alb = float3(0.8, 0.55, 0.2); }
                if (rr < 0.012) { alb = float3(0.85, 0.65, 0.3); }
                em = float3(1.0, 0.85, 0.55) * 0.5 * smoothstep(0.9, 0.93, prog) * (1.0 - smoothstep(0.96, 1.0, prog));
            }
        } else if (m < 31.5) {
            float i = length(p.xz - float2(0.1, 0.33)) < length(p.xz - float2(0.27, 0.3)) ? 0.0 : 1.0;
            float3 g = fluteP(p, i) / 1.6;
            alb = float3(0.14, 0.15, 0.17);
            if (g.y > 0.1 && g.y < 0.185) {
                alb = float3(0.0);
                em = float3(1.0, 0.76, 0.32) * 0.5;
                if (h3(floor(float3(g.x, g.y - uTime * 0.06, g.z) * 160.0)) > 0.92) { em += float3(1.0, 0.95, 0.8) * 0.9; }
            }
        } else {
            alb = float3(0.6, 0.46, 0.24) * (0.78 + 0.22 * n2(p.xz * 40.0));
            float hh = h3(floor(p * 95.0));
            if (hh > 0.88) { em = float3(1.0, 0.9, 0.7) * pow(0.5 + 0.5 * sin(uTime * 3.0 + hh * 60.0), 8.0) * 3.0; }
        }
        float3 amb = mix(float3(0.42, 0.3, 0.32), float3(0.34, 0.33, 0.4), TH) * (0.45 + 0.3 * n.y);
        float3 col = alb * (dif * float3(1.0, 0.9, 0.78) * 1.15 + amb) * ao + em;
        float3 rv = reflect(normalize(p - float3(0.0, 0.5, 3.0)), n);
        if (m > 12.5 && m < 13.5) { col += env(rv) * float3(1.0, 0.8, 0.4) * 0.6; }
        if ((m > 23.5 && m < 24.5) || (m > 30.5 && m < 31.5)) {
            col += env(rv) * 0.45 + float3(1.0) * pow(max(dot(rv, L), 0.0), 60.0) * 1.2;
        }
        return col;
    }

    // soft gold bursts behind the clock (New Year only)
    float3 fireworks(float3 e, float3 d, float L) {
        float3 g = float3(0.0);
        for (int b = 0; b < 2; b++) {
            float fb = float(b);
            float per = 2.3 + fb * 0.55;
            float tt = uTime + fb * 1.15;
            float t = mod(tt, per);
            float id = floor(tt / per) * 5.0 + fb * 11.0;
            // one burst on each side of the clock so the rising trail stays visible
            float3 C = float3((fb * 2.0 - 1.0) * (0.3 + h1(id) * 0.14), 0.28 + h1(id + 2.0) * 0.2, -0.2 - h1(id + 4.0) * 0.2);
            float3 hue = mix(float3(1.0, 0.78, 0.42), float3(1.0, 0.95, 0.85), h1(id + 6.0)) * 0.7;
            // launch: a rocket climbs from the glitter to the burst point, easing out, with a fading trail
            float lt = 0.55;
            if (t < lt) {
                for (int j = 0; j < 8; j++) {
                    float fj = float(j);
                    float u = max(t - fj * 0.045, 0.0) / lt;
                    float ease = 1.0 - (1.0 - u) * (1.0 - u);
                    float3 P = mix(float3(C.x, -0.36, C.z), C, ease) + float3(0.008 * sin(u * 18.0 + id), 0.0, 0.0);
                    float3 w = P - e;
                    float3 x = w - d * clamp(dot(w, d), 0.0, L);
                    g += float3(1.0, 0.86, 0.62) * 0.00009 / (dot(x, x) + 0.00004) * (1.0 - fj / 8.0);
                }
            }
            float e2 = max(t - lt, 0.0);
            float fade = clamp(1.0 - e2 / (per - lt), 0.0, 1.0) * step(lt, t);
            for (int k = 0; k < 16; k++) {
                float fk = float(k);
                float z = h1(id + fk * 1.3) * 2.0 - 1.0;
                float a = h1(id + fk * 2.7) * 6.2831;
                float rr = sqrt(1.0 - z * z);
                float3 P = C + float3(rr * cos(a), z, rr * sin(a)) * 0.26 * (1.0 - exp(-e2 * 3.0)) - float3(0.0, 0.07 * e2 * e2, 0.0);
                float3 w = P - e;
                float3 x = w - d * clamp(dot(w, d), 0.0, L);
                g += hue * 0.00007 / (dot(x, x) + 0.00008) * fade * fade;
            }
        }
        return g;
    }

    // snowflakes (Christmas) or twinkling gold glitter (New Year) in depth slices through the water
    float3 flakes(float3 e, float3 d, float L, float3 rt) {
        float3 acc = float3(0.0);
        for (int k = 0; k < 6; k++) {
            float fk = float(k);
            float3 P = e + d * (L * (fk + 0.5) / 6.0);
            float2 g = float2(dot(P, rt), P.y) * 13.0;
            g.y += uTime * (0.5 - 1.8 * uShake) + fk * 3.7;
            g.x += sin(g.y * 0.6 + uTime * 0.8 + fk) * (0.3 + 2.4 * uShake);
            float2 ci = floor(g);
            float hh = h2(ci + fk * 17.0);
            if (hh > 0.8 - 0.22 * uShake) {
                float2 o = float2(h2(ci + 1.3), h2(ci + 2.1)) - 0.5;
                float dist = length(fract(g) - 0.5 - o * 0.6);
                float3 sc = float3(1.0) * smoothstep(0.11, 0.02, dist) * 0.75;
                float3 cc = mix(float3(1.0, 0.8, 0.45), float3(1.0, 0.95, 0.86), step(0.55, h2(ci + 9.0)));
                float3 cf = cc * smoothstep(0.09, 0.02, dist) * (0.2 + 2.2 * pow(abs(sin(uTime * 3.0 + hh * 40.0)), 10.0));
                acc += mix(sc, cf, TH);
            }
        }
        return acc;
    }

    // pedestal: a gold collar hugging the glass, a body that flares out like a bell, and a wide plinth
    float2 baseSDF(float3 p) {
        float t = clamp((-0.86 - p.y) / 0.39, 0.0, 1.0);
        float rb = mix(0.66, 0.95, pow(t, 1.7));
        float2 res = float2(max(length(p.xz) - rb, abs(p.y + 1.055) - 0.195) * 0.6, 1.0);
        res = U(res, sdCyl(p - float3(0.0, -1.315, 0.0), 0.99, 0.04) - 0.015, 3.0);
        res = U(res, sdCyl(p - float3(0.0, -0.8, 0.0), 0.68, 0.06) - 0.008, 2.0);
        res = U(res, sdTorus(p - float3(0.0, -0.735, 0.0), float2(0.68, 0.016)), 2.0);
        res = U(res, sdTorus(p - float3(0.0, -1.25, 0.0), float2(0.96, 0.022)), 2.0);
        return res;
    }
    float3 baseN(float3 p) {
        float2 e = float2(0.0015, -0.0015);
        return normalize(e.xyy * baseSDF(p + e.xyy).x + e.yyx * baseSDF(p + e.yyx).x +
                         e.yxy * baseSDF(p + e.yxy).x + e.xxx * baseSDF(p + e.xxx).x);
    }

    // greeting texture: white letters on black, wrapping around the base
    float tm(float2 uv) { return float(uText.eval(uv * float2(4096.0, 256.0)).r); }

    float3 shadeBase(float3 p, float3 rd, float m) {
        float3 n = baseN(p);
        float txt = 0.0;
        float3 tem = float3(0.0);
        float shine = 0.0;
        if (m < 1.5 && uTextOn > 0.5) {
            float ta = atan(p.x, p.z);
            float v = (p.y + 1.225) / 0.33;
            if (v > 0.0 && v < 1.0) {
                float2 tuv = float2(ta / 6.2831853 + 0.5, 1.0 - v);
                float c0 = tm(tuv);
                // emboss: bend the normal along the letter edges
                float hx = tm(tuv + float2(3.0 / 4096.0, 0.0)) - tm(tuv - float2(3.0 / 4096.0, 0.0));
                float hy = tm(tuv - float2(0.0, 3.0 / 256.0)) - tm(tuv + float2(0.0, 3.0 / 256.0));
                float3 tg = float3(cos(ta), 0.0, -sin(ta));
                n = normalize(n - (tg * hx + float3(0.0, 1.0, 0.0) * hy) * 1.2);
                txt = smoothstep(0.3, 0.7, c0);
                // marquee: two rows of chasing bulbs framing the greeting
                float bx = tuv.x * 130.0;
                float bc = floor(bx);
                float3 xb = mod(bc, 3.0) < 1.0 ? float3(1.0, 0.12, 0.08) : (mod(bc, 3.0) < 2.0 ? float3(0.15, 1.0, 0.3) : float3(1.0, 0.75, 0.25));
                float3 nb = mod(bc, 2.0) < 1.0 ? float3(1.0, 0.93, 0.78) : float3(1.0, 0.72, 0.32);
                float3 bcol = mix(xb, nb, TH);
                for (int k = 0; k < 2; k++) {
                    float row = k == 0 ? 0.1 : 0.9;
                    float dd = length(float2((fract(bx) - 0.5) * 0.045, (v - row) * 0.32));
                    float chase = pow(0.5 + 0.5 * sin(uTime * 4.0 - bc * 0.9 + float(k) * 3.14), 4.0);
                    tem += bcol * (smoothstep(0.011, 0.004, dd) * (0.25 + 3.5 * chase) + smoothstep(0.03, 0.0, dd) * 0.25 * chase);
                }
                // light wave through the letters and a soft glow around them
                tem += mix(float3(1.0, 0.7, 0.35), float3(1.0, 0.85, 0.55), TH) * txt * (0.15 + 0.9 * pow(0.5 + 0.5 * sin(uTime * 2.2 - tuv.x * 40.0), 6.0));
                float halo = (tm(tuv + float2(10.0 / 4096.0, 0.0)) + tm(tuv - float2(10.0 / 4096.0, 0.0)) +
                              tm(tuv + float2(0.0, 10.0 / 256.0)) + tm(tuv - float2(0.0, 10.0 / 256.0))) * 0.25;
                tem += mix(float3(1.0, 0.55, 0.2), float3(1.0, 0.8, 0.45), TH) * halo * (1.0 - txt) * 0.35 * (0.75 + 0.25 * sin(uTime * 1.7));
                float sx = tuv.x - fract(uTime * 0.07) * 1.4 + 0.2;
                shine = exp(-sx * sx * 900.0) * txt;
            }
        }
        float3 rr = reflect(rd, n);
        float3 er = env(rr);
        float3 L = normalize(float3(-0.5, 0.75, 0.45));
        float dif = clamp(dot(n, L), 0.0, 1.0);
        float fres = 0.2 + 0.8 * pow(1.0 - max(dot(n, -rd), 0.0), 3.0);
        if (m > 1.5 && m < 2.5) { return er * float3(1.0, 0.78, 0.42) * 1.3 + float3(0.3, 0.2, 0.08) * dif; }
        if (m > 2.5) {
            float3 pl = mix(float3(0.16, 0.06, 0.03), float3(0.012, 0.013, 0.022), TH);
            return pl * (dif * 1.1 + 0.3) + er * mix(0.12, 0.3, TH) * fres;
        }
        float ang = atan(p.z, p.x);
        float3 wood = float3(0.34, 0.13, 0.06) * (0.72 + 0.28 * sin(ang * 38.0 + n2(float2(ang * 3.0, p.y * 8.0)) * 5.0));
        float3 lac = float3(0.016, 0.018, 0.03);
        float3 alb = mix(wood, lac, TH);
        float3 amb = mix(float3(0.25, 0.15, 0.12), float3(0.15, 0.17, 0.3), TH);
        float3 body = alb * (dif * 1.1 + amb) + er * mix(0.06, 0.25, TH) * fres;
        float3 gold = er * float3(1.0, 0.8, 0.45) * 1.4 + float3(0.55, 0.38, 0.14) * (dif + 0.25) +
                      float3(1.0, 0.9, 0.7) * pow(max(dot(rr, L), 0.0), 30.0) * 1.5;
        return mix(body, gold, txt) + tem + float3(1.0, 0.92, 0.75) * shine * 2.5;
    }

    // three layers of noise turning around the middle; what shows through it has lost its colour
    float3 blizzard(float3 p, float3 rt, float3 col) {
        float2 g = float2(dot(p, rt), p.y);
        float r = length(g);
        float w = uTime * 0.4 + 2.2 * (1.0 - r);
        g = float2(g.x * cos(w) - g.y * sin(w), g.x * sin(w) + g.y * cos(w));
        float n = 0.5 * n2(g * 3.0 + uTime * 0.25) + 0.32 * n2(g * 7.0 - uTime * 0.5) + 0.18 * n2(g * 19.0 + uTime);
        float3 storm = mix(mix(float3(0.16, 0.22, 0.34), float3(0.8, 0.86, 0.95), n),
                           mix(float3(0.01, 0.015, 0.05), float3(0.95, 0.68, 0.3), n * n * 1.2), TH);
        // something in there is glowing
        storm += float3(1.0, 0.62, 0.28) * exp(-r * r * 5.0) * (0.22 + 0.1 * sin(uTime * 1.3));
        float3 shade = float3(dot(col, float3(0.3, 0.6, 0.1))) * mix(float3(0.75, 0.85, 1.0), float3(1.0, 0.85, 0.6), TH);
        return mix(mix(col, shade, smoothstep(0.0, 0.5, uHide)), storm, smoothstep(0.0, 1.0, uHide * 1.75 - 0.75 * n));
    }

    // water-filled glass: refract into the scene, add snow, reflect the room at grazing angles
    float3 glass(float3 p, float3 rd, float3 rt) {
        float3 n = normalize(p);
        float fr = 0.04 + 0.96 * pow(1.0 - max(dot(n, -rd), 0.0), 5.0);
        float3 rr = reflect(rd, n);
        float3 d = refract(rd, n, 1.0 / 1.33);
        float tx = -2.0 * dot(p, d);
        // behind a full blizzard nothing shows: start past the exit, so neither loop marches
        float t = uHide < 1.0 ? 0.002 : 1000.0;
        float2 m = float2(0.0);
        bool hit = false;
        // stage 1: long cheap march against the bounds; stage 2: short exact march from there
        for (int i = 0; i < 36; i++) {
            float dl = sceneLite(p + d * t);
            if (dl < 0.004 || t > tx) { break; }
            t += dl;
        }
        for (int i = 0; i < 22; i++) {
            if (t > tx) { break; }
            m = scene(p + d * t);
            if (m.x < 0.0015) { hit = true; break; }
            t += m.x;
        }
        float3 col;
        float L;
        if (hit) {
            col = shadeIn(p + d * t, m.y);
            L = t;
        } else {
            L = tx;
            float3 q = p + d * tx;
            col = env(refract(d, -normalize(q), 1.33)) * 0.8;
        }
        if (NY) { col += fireworks(p, d, L); }
        if (uHide > 0.0) { col = blizzard(p, rt, col); }
        col += flakes(p, d, L, rt);
        col *= mix(float3(0.97, 0.98, 1.0), float3(0.94, 0.96, 1.0), TH);
        col *= 0.72 + 0.28 * smoothstep(0.0, 0.35, dot(n, -rd));
        float3 c = mix(col, env(rr), fr);
        c += float3(1.0) * pow(max(dot(rr, normalize(float3(0.55, 0.6, 0.6))), 0.0), 220.0) * 1.5;
        return c;
    }

    float3 table(float3 p, float3 rd) {
        float3 wood = float3(0.17, 0.075, 0.04) * (0.7 + 0.3 * n2(float2(p.x * 1.5, p.z * 26.0)));
        float3 mar = float3(0.03, 0.032, 0.048) + float3(0.05, 0.045, 0.04) * smoothstep(0.94, 1.0, sin(p.x * 3.0 + n2(p.xz * 2.0) * 6.0));
        float3 c = mix(wood, mar, TH);
        c *= 0.25 + 0.75 * smoothstep(0.75, 1.9, length(p.xz));
        c += env(reflect(rd, float3(0.0, 1.0, 0.0))) * mix(0.05, 0.12, TH);
        return mix(c, env(rd) * 0.6, smoothstep(4.0, 9.0, length(p.xz)));
    }

    half4 main(float2 fragCoord) {
        // landscape screens (desktop, menu cards) zoom out a little so the base isn't cut off
        float2 uv = (fragCoord - 0.5 * uResolution) / max(min(uResolution.x, uResolution.y * 0.8), 1.0);
        uv.y = -uv.y;
        // gentle sway keeps the clock and the greeting facing the viewer; Santa circles on his own
        float a = uYaw + 0.45 * sin(uTime * 0.12);
        float3 ta = float3(0.0, -0.3, 0.0);
        float3 ro = ta + float3(sin(a) * 3.7, 0.75, cos(a) * 3.7);
        float3 f = normalize(ta - ro);
        float3 rt = normalize(cross(f, float3(0.0, 1.0, 0.0)));
        float3 up = cross(rt, f);
        float3 rd = normalize(f * 1.3 + uv.x * rt + uv.y * up);

        float b = dot(ro, rd);
        float h = b * b - (dot(ro, ro) - 1.0);
        float tS = h > 0.0 ? -b - sqrt(h) : 1e9;
        float tB = 0.0;
        float mB = -1.0;
        for (int i = 0; i < 36; i++) {
            float2 d = baseSDF(ro + rd * tB);
            if (d.x < 0.001) { mB = d.y; break; }
            tB += d.x;
            if (tB > 9.0) { break; }
        }
        if (mB < 0.0) { tB = 1e9; }
        float tT = rd.y < 0.0 ? (-1.37 - ro.y) / rd.y : 1e9;
        float tm0 = min(tS, min(tB, tT));
        float3 col;
        if (tm0 > 1e8) {
            col = env(rd);
        } else if (tm0 == tB) {
            col = shadeBase(ro + rd * tB, rd, mB);
        } else if (tm0 == tS) {
            col = glass(ro + rd * tS, rd, rt);
        } else {
            col = table(ro + rd * tT, rd);
        }
        col *= 1.0 - 0.3 * dot(uv, uv);
        col = (col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14);
        col = pow(clamp(col, 0.0, 1.0), float3(0.4545));
        return half4(half3(col), 1.0);
    }
"""

    const val XMAS = HEAD_XMAS + COMMON + SCENE_XMAS + RENDER
    const val NEW_YEAR = HEAD_NY + COMMON + SCENE_NY + RENDER
}
