package com.aiyu.retrocam.core.gl

/**
 * GLSL ES 1.00 sources (run in an ES 3.0 context). Maths and pass order: docs/03. The bright and final passes come
 * in two variants, camera stream (`samplerExternalOES`) and decoded bitmap (`sampler2D`), made by text substitution.
 */
internal object Shaders {
    /** vUV: output position 0..1. vTex: where the input is sampled (uTexMatrix · vUV). */
    const val VERTEX = """
attribute vec4 aPos;
attribute vec2 aUV;
uniform mat4 uTexMatrix;
varying vec2 vUV;
varying vec2 vTex;
void main() {
    gl_Position = aPos;
    vUV = aUV;
    vTex = (uTexMatrix * vec4(aUV, 0.0, 1.0)).xy;
}
"""

    private const val EXTERNAL_HEADER = "#extension GL_OES_EGL_image_external : require\n"

    fun variant(source: String, external: Boolean) =
        if (external) EXTERNAL_HEADER + source.replace("SAMPLER", "samplerExternalOES") else source.replace("SAMPLER", "sampler2D")

    /** Highlights above the threshold, in linear light, into the small bloom buffer. */
    const val BRIGHT = """
precision highp float;
varying vec2 vTex;
uniform SAMPLER uTex;
uniform float uExposure;
uniform float uThreshold;
void main() {
    vec3 lin = pow(texture2D(uTex, vTex).rgb, vec3(2.2)) * exp2(uExposure);
    gl_FragColor = vec4(max(lin - uThreshold, 0.0) / (1.0 - uThreshold), 1.0);
}
"""

    /** 9-tap separable Gaussian along uDir (one texel times the spacing). */
    const val BLUR = """
precision highp float;
varying vec2 vUV;
uniform sampler2D uTex;
uniform vec2 uDir;
void main() {
    vec3 c = texture2D(uTex, vUV).rgb * 0.2270270270;
    c += (texture2D(uTex, vUV + uDir).rgb + texture2D(uTex, vUV - uDir).rgb) * 0.1945945946;
    c += (texture2D(uTex, vUV + 2.0 * uDir).rgb + texture2D(uTex, vUV - 2.0 * uDir).rgb) * 0.1216216216;
    c += (texture2D(uTex, vUV + 3.0 * uDir).rgb + texture2D(uTex, vUV - 3.0 * uDir).rgb) * 0.0540540541;
    c += (texture2D(uTex, vUV + 4.0 * uDir).rgb + texture2D(uTex, vUV - 4.0 * uDir).rgb) * 0.0162162162;
    gl_FragColor = vec4(c, 1.0);
}
"""

    /** Plain copy of a 2D texture (the extra-pass ping-pong and tests). */
    const val COPY = """
precision highp float;
varying vec2 vUV;
uniform sampler2D uTex;
void main() { gl_FragColor = texture2D(uTex, vUV); }
"""

    /** The whole look, in the order of docs/03. */
    const val FINAL = """
precision highp float;
varying vec2 vUV;
varying vec2 vTex;
uniform SAMPLER uTex;
uniform sampler2D uBloom;
uniform vec2 uRes;
uniform vec2 uTexel;
uniform float uStrength;
uniform float uSeed;
uniform float uExposure;
uniform float uTemp;
uniform float uTint;
uniform mat3 uMix;
uniform float uRolloff;
uniform float uBloomAmt;
uniform float uHalation;
uniform vec3 uHalColor;
uniform float uContrast;
uniform float uFade;
uniform float uSat;
uniform vec3 uShadowTint;
uniform vec3 uHighTint;
uniform float uMono;
uniform float uSoftness;
uniform mat4 uTexMatrix;
uniform vec3 uSlope;
uniform vec3 uOffset;
uniform vec3 uPower;
uniform float uHue[6];
uniform float uHueSat[6];
uniform float uHslOn;
uniform float uJpeg;
uniform float uBlockPx;
uniform float uGrainColor;
uniform float uHotspot;
uniform float uDistortion;
uniform float uSmear;
uniform float uSharpen;
uniform float uAberration;
uniform float uVignette;
uniform float uGrain;
uniform float uGrainPx;
uniform float uChroma;
uniform float uLeak;
uniform vec2 uLeakPos;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

// Dave Hoskins "hash without sine": stable at large coordinates on mobile GPUs.
float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}
vec3 hash32(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yxz + 33.33);
    return fract((p3.xxy + p3.yzz) * p3.zyx);
}
float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash12(i);
    float b = hash12(i + vec2(1.0, 0.0));
    float c = hash12(i + vec2(0.0, 1.0));
    float d = hash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}
vec3 src(vec2 t) { return texture2D(uTex, t).rgb; }
// Input coordinate of an output position, for effects that sample elsewhere in the frame.
vec3 at(vec2 uv) { return src((uTexMatrix * vec4(uv, 0.0, 1.0)).xy); }

vec3 toHsv(vec3 c) {
    float mx = max(c.r, max(c.g, c.b));
    float mn = min(c.r, min(c.g, c.b));
    float d = mx - mn;
    float h = 0.0;
    if (d > 1e-5) {
        if (mx == c.r) h = mod((c.g - c.b) / d, 6.0);
        else if (mx == c.g) h = (c.b - c.r) / d + 2.0;
        else h = (c.r - c.g) / d + 4.0;
    }
    return vec3(h / 6.0, mx > 1e-5 ? d / mx : 0.0, mx);
}
vec3 fromHsv(vec3 c) {
    vec3 k = clamp(abs(mod(c.x * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
    return c.z * mix(vec3(1.0), k, c.y);
}

void main() {
    vec2 t = vTex;
    vec2 buv = vUV; // where this pixel's glow is, in the bloom buffer
    vec3 orig = src(t);
    if (uDistortion > 0.0) {
        // Barrel: sample further out toward the edges, normalised so the corners land on the input corners.
        vec2 hs = 0.5 * uRes / max(uRes.x, uRes.y);
        vec2 d = (vUV - 0.5) * 2.0 * hs;
        float k = uDistortion * 0.6;
        vec2 uv = 0.5 + (vUV - 0.5) * (1.0 + k * dot(d, d)) / (1.0 + k * dot(hs, hs));
        t = (uTexMatrix * vec4(uv, 0.0, 1.0)).xy;
        buv = uv;
    }

    // Optics, display space: lateral chromatic aberration, then CCD-era sharpening halo.
    vec2 ca = (t - 0.5) * uAberration;
    vec3 c = vec3(src(t + ca).r, src(t).g, src(t - ca).b);
    // Early in-camera JPEG at a ~2 MP native scale: luma smoothed toward its 8x8 block where the block is flat,
    // chroma taken from the coarser 4:2:0 grid and pulled toward the block's colour (the blotchy CCD JPEG colour).
    if (uJpeg > 0.0) {
        vec2 px = vUV * uRes;
        vec2 cell = (floor(px / uBlockPx) + 0.5) * uBlockPx;
        vec2 q = vec2(uBlockPx * 0.25);
        vec3 b0 = at((cell + vec2(-q.x, -q.y)) / uRes);
        vec3 b1 = at((cell + vec2(q.x, -q.y)) / uRes);
        vec3 b2 = at((cell + vec2(-q.x, q.y)) / uRes);
        vec3 b3 = at((cell + vec2(q.x, q.y)) / uRes);
        vec3 mean = (b0 + b1 + b2 + b3) * 0.25;
        vec3 chromaSite = at((floor(px / (uBlockPx * 0.25)) + 0.5) * uBlockPx * 0.25 / uRes);
        float y = dot(c, LUMA);
        float yMean = dot(mean, LUMA);
        float even = 1.0 - smoothstep(0.01, 0.05, abs(y - yMean) + length(b0 - b3) * 0.5);
        y = mix(y, yMean, uJpeg * 0.35 * even);
        vec3 chroma = mix(chromaSite - dot(chromaSite, LUMA), mean - yMean, uJpeg * 0.5);
        c = mix(c, vec3(y) + chroma, uJpeg);
    }
    // Softness: a 3x3 tent blur a texel or two wide, the mush of a 2-3 MP sensor behind a plastic lens.
    // (Sparse taps further apart read as ghost copies, not blur.)
    if (uSoftness > 0.0) {
        vec2 r = uTexel * (1.0 + 1.5 * uSoftness);
        vec3 s = c * 0.25
            + (src(t + vec2(r.x, 0.0)) + src(t - vec2(r.x, 0.0)) + src(t + vec2(0.0, r.y)) + src(t - vec2(0.0, r.y))) * 0.125
            + (src(t + r) + src(t - r) + src(t + vec2(r.x, -r.y)) + src(t + vec2(-r.x, r.y))) * 0.0625;
        c = mix(c, s, min(uSoftness * 1.5, 1.0));
    }
    if (uSharpen > 0.0) {
        vec3 n = (src(t + vec2(uTexel.x, 0.0)) + src(t - vec2(uTexel.x, 0.0))
                + src(t + vec2(0.0, uTexel.y)) + src(t - vec2(0.0, uTexel.y))) * 0.25;
        c += (c - n) * uSharpen;
    }

    // Linear light: exposure, white balance, dye crosstalk, bloom + halation, highlight roll-off.
    vec3 lin = pow(max(c, 0.0), vec3(2.2)) * exp2(uExposure);
    lin *= vec3(1.0 + 0.2 * uTemp, 1.0 - 0.15 * uTint, 1.0 - 0.2 * uTemp);
    if (uHotspot > 0.0) {
        vec2 hv = (vUV - 0.5) * uRes / min(uRes.x, uRes.y);
        lin *= 1.0 + uHotspot * 1.6 * exp(-dot(hv, hv) / 0.09) - uHotspot * 0.35;
    }
    lin = uMix * lin;
    vec3 b = texture2D(uBloom, buv).rgb;
    lin += b * uBloomAmt + dot(b, LUMA) * uHalColor * uHalation;
    if (uSmear > 0.0) {
        // Interline CCD: charge from a clipped light leaks into its whole column during readout.
        vec3 col = vec3(0.0);
        // Gated on luminance so only hot lights streak, not bright sky or saturated colour.
        for (int i = 0; i < 24; i++) {
            vec3 s = texture2D(uBloom, vec2(buv.x, (float(i) + 0.5) / 24.0)).rgb;
            col += s * smoothstep(0.3, 0.7, dot(s, LUMA));
        }
        lin += col / 24.0 * uSmear * 6.0;
    }
    vec3 y = max(lin - 0.6, 0.0) / 0.4;
    vec3 rolled = mix(lin, 0.6 + 0.4 * y / (1.0 + y), step(0.6, lin));
    lin = mix(min(lin, 1.0), rolled, uRolloff);

    // Display space: tone, colour.
    c = pow(clamp(lin, 0.0, 1.0), vec3(1.0 / 2.2));
    c = pow(max(c * uSlope + uOffset, 0.0), uPower);
    if (uMono > 0.5) c = vec3(dot(c, LUMA));
    if (uContrast >= 0.0) c = mix(c, smoothstep(0.0, 1.0, c), uContrast);
    else c = mix(c, 0.5 + (c - 0.5) * 0.6, -uContrast);
    c = uFade + c * (1.0 - uFade);
    if (uHslOn > 0.5) {
        vec3 h = toHsv(clamp(c, 0.0, 1.0));
        float shift = 0.0;
        float sat = 0.0;
        for (int i = 0; i < 6; i++) {
            float d = abs(fract(h.x - float(i) / 6.0 + 0.5) - 0.5);
            float w = (1.0 - smoothstep(0.0, 1.0 / 6.0, d)) * smoothstep(0.0, 0.15, h.y); // greys keep their hue-less look
            shift += w * uHue[i];
            sat += w * uHueSat[i];
        }
        h.x = fract(h.x + shift / 360.0);
        h.y = clamp(h.y * (1.0 + sat), 0.0, 1.0);
        c = fromHsv(h);
    }
    float l = dot(c, LUMA);
    c += uShadowTint * (1.0 - l) * (1.0 - l) + uHighTint * l * l;
    c = mix(vec3(l), c, uSat);

    // Vignette (aspect-correct) and light leak (screen blend).
    vec2 v = (vUV - 0.5) * uRes / min(uRes.x, uRes.y);
    c *= mix(1.0, 1.0 - smoothstep(0.2, 0.8, length(v)), uVignette);
    vec3 leak = uLeak * (1.0 - smoothstep(0.0, 0.6, distance(vUV, uLeakPos))) * vec3(1.0, 0.45, 0.15);
    c = 1.0 - (1.0 - c) * (1.0 - clamp(leak, 0.0, 1.0));

    // Noise: grain sized relative to the frame, strongest in shadows; per-channel sensor noise in the shadows.
    vec2 g = gl_FragCoord.xy / uGrainPx + uSeed * vec2(17.3, 31.7);
    float n = (vnoise(g) + 0.5 * vnoise(g * 2.03 + 7.1)) / 1.5 - 0.5;
    vec3 grain = vec3(n);
    if (uGrainColor > 0.0) {
        // Each dye layer has its own grain clumps: colour speckle in the shadows of colour negative film.
        vec3 dyes = vec3(n, vnoise(g + 41.7) - 0.5, vnoise(g + 83.3) - 0.5);
        grain = mix(grain, dyes, uGrainColor);
    }
    c += grain * 2.0 * uGrain * 0.12 * mix(1.0, 0.4, l);
    c += (hash32(gl_FragCoord.xy + uSeed * 53.7) - 0.5) * uChroma * 0.15 * (1.0 - l);

    gl_FragColor = vec4(clamp(mix(orig, c, uStrength), 0.0, 1.0), 1.0);
}
"""
}
