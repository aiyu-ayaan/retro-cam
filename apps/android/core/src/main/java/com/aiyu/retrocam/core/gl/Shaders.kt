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

void main() {
    vec2 t = vTex;
    vec3 orig = src(t);

    // Optics, display space: lateral chromatic aberration, then CCD-era sharpening halo.
    vec2 ca = (t - 0.5) * uAberration;
    vec3 c = vec3(src(t + ca).r, orig.g, src(t - ca).b);
    // Softness: a 4-tap box a few texels wide, the mush of a 2-3 MP sensor behind a plastic lens.
    if (uSoftness > 0.0) {
        vec2 r = uTexel * (1.0 + 3.0 * uSoftness);
        vec3 s = (src(t + r) + src(t - r) + src(t + vec2(r.x, -r.y)) + src(t + vec2(-r.x, r.y))) * 0.25;
        c = mix(c, s, uSoftness);
    }
    if (uSharpen > 0.0) {
        vec3 n = (src(t + vec2(uTexel.x, 0.0)) + src(t - vec2(uTexel.x, 0.0))
                + src(t + vec2(0.0, uTexel.y)) + src(t - vec2(0.0, uTexel.y))) * 0.25;
        c += (c - n) * uSharpen;
    }

    // Linear light: exposure, white balance, dye crosstalk, bloom + halation, highlight roll-off.
    vec3 lin = pow(max(c, 0.0), vec3(2.2)) * exp2(uExposure);
    lin *= vec3(1.0 + 0.2 * uTemp, 1.0 - 0.15 * uTint, 1.0 - 0.2 * uTemp);
    lin = uMix * lin;
    vec3 b = texture2D(uBloom, vUV).rgb;
    lin += b * uBloomAmt + dot(b, LUMA) * uHalColor * uHalation;
    vec3 y = max(lin - 0.6, 0.0) / 0.4;
    vec3 rolled = mix(lin, 0.6 + 0.4 * y / (1.0 + y), step(0.6, lin));
    lin = mix(min(lin, 1.0), rolled, uRolloff);

    // Display space: tone, colour.
    c = pow(clamp(lin, 0.0, 1.0), vec3(1.0 / 2.2));
    if (uMono > 0.5) c = vec3(dot(c, LUMA));
    if (uContrast >= 0.0) c = mix(c, smoothstep(0.0, 1.0, c), uContrast);
    else c = mix(c, 0.5 + (c - 0.5) * 0.6, -uContrast);
    c = uFade + c * (1.0 - uFade);
    float l = dot(c, LUMA);
    c += uShadowTint * (1.0 - l) * (1.0 - l) + uHighTint * l * l;
    c = mix(vec3(l), c, uSat);

    // Vignette (aspect-correct) and light leak (screen blend).
    vec2 v = (vUV - 0.5) * uRes / min(uRes.x, uRes.y);
    c *= mix(1.0, smoothstep(0.8, 0.2, length(v)), uVignette);
    vec3 leak = uLeak * smoothstep(0.6, 0.0, distance(vUV, uLeakPos)) * vec3(1.0, 0.45, 0.15);
    c = 1.0 - (1.0 - c) * (1.0 - clamp(leak, 0.0, 1.0));

    // Noise: grain sized relative to the frame, strongest in shadows; per-channel sensor noise in the shadows.
    vec2 g = gl_FragCoord.xy / uGrainPx + uSeed * vec2(17.3, 31.7);
    float n = (vnoise(g) + 0.5 * vnoise(g * 2.03 + 7.1)) / 1.5 - 0.5;
    c += n * 2.0 * uGrain * 0.12 * mix(1.0, 0.4, l);
    c += (hash32(gl_FragCoord.xy + uSeed * 53.7) - 0.5) * uChroma * 0.15 * (1.0 - l);

    gl_FragColor = vec4(clamp(mix(orig, c, uStrength), 0.0, 1.0), 1.0);
}
"""
}
