package com.aiyu.retrocam.core.film

/**
 * One "camera" in the app: a named look built only from shader parameters.
 *
 * No LUT images: every look is procedural, so it renders identically on the
 * live preview and on the full-resolution capture, at any size. The effect
 * modules mirror the ones found in the reference app's shader folder
 * (see development/docs/02-reverse-engineering.md); the numbers are our own,
 * tuned from the research in development/docs/03-filter-recipes.md.
 *
 * Colour offsets ([shadowTint], [highlightTint]) are added in display space and
 * are small: 0.05 is already a clear cast.
 */
data class FilmStock(
    val id: String,
    val name: String,
    val tagline: String,
    /** Two swatch colours (ARGB) for the picker chip. UI only. */
    val swatch: Pair<Long, Long>,
    // Exposure and white balance, applied in linear light.
    val exposure: Float = 0f,          // stops
    val temperature: Float = 0f,       // -1 cool .. +1 warm
    val tint: Float = 0f,              // -1 green .. +1 magenta
    /** Row-major 3x3 channel mix: emulates dye-layer crosstalk. Identity = none. */
    val channelMix: FloatArray = IDENTITY,
    // Highlights.
    val highlightRolloff: Float = 0f,  // 0 hard digital clip .. 1 soft film shoulder
    val bloom: Float = 0f,             // glow added from blurred highlights
    val bloomThreshold: Float = 0.8f,  // linear-light level where glow starts
    val halation: Float = 0f,          // red-orange fringe around highlights
    val halationColor: FloatArray = floatArrayOf(1f, 0.25f, 0.08f),
    // Tone and colour, in display space.
    val contrast: Float = 0f,          // -1 flat .. +1 S-curve
    val fade: Float = 0f,              // black lift, 0 .. 0.25
    val saturation: Float = 1f,
    val shadowTint: FloatArray = ZERO,
    val highlightTint: FloatArray = ZERO,
    val mono: Boolean = false,
    // Optics and sensor.
    val sharpen: Float = 0f,           // CCD-era in-camera sharpening halo
    val aberration: Float = 0f,        // lateral chromatic aberration, fraction of frame
    val vignette: Float = 0f,
    // Noise.
    val grain: Float = 0f,             // luminance-weighted film grain
    val grainSize: Float = 1f,         // relative grain size (1 = fine)
    val chromaNoise: Float = 0f,       // per-channel sensor noise (CCD)
    // Extras.
    val lightLeak: Float = 0f,
    val dateStamp: Boolean = false,
) {
    companion object {
        val IDENTITY = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        val ZERO = floatArrayOf(0f, 0f, 0f)

        /** Mild crosstalk: each channel borrows a little of its neighbours. */
        private fun crosstalk(k: Float) = floatArrayOf(
            1f - 2 * k, k, k,
            k, 1f - 2 * k, k,
            k, k, 1f - 2 * k,
        )

        val ALL = listOf(
            FilmStock(
                id = "ccd03", name = "CCD '03", tagline = "Early-2000s pocket digicam",
                swatch = 0xFF7FB3D5 to 0xFFE8EEF2,
                exposure = 0.15f, temperature = -0.25f, tint = -0.1f,
                highlightRolloff = 0f, bloom = 0.35f, bloomThreshold = 0.7f,
                contrast = 0.25f, saturation = 1.12f,
                shadowTint = floatArrayOf(-0.01f, 0.02f, 0.03f),
                sharpen = 0.8f, aberration = 0.0015f, vignette = 0.15f,
                chromaNoise = 0.35f, grain = 0.1f, dateStamp = true,
            ),
            FilmStock(
                id = "gold200", name = "Sunny 200", tagline = "Warm consumer colour negative",
                swatch = 0xFFF2B84B to 0xFFE8553A,
                exposure = 0.1f, temperature = 0.35f, tint = 0.05f,
                channelMix = crosstalk(0.04f),
                highlightRolloff = 0.7f, bloom = 0.12f, halation = 0.15f,
                contrast = 0.2f, fade = 0.04f, saturation = 1.1f,
                shadowTint = floatArrayOf(0.02f, 0.0f, -0.02f),
                highlightTint = floatArrayOf(0.03f, 0.015f, -0.03f),
                vignette = 0.25f, grain = 0.35f, grainSize = 1.2f,
            ),
            FilmStock(
                id = "soft400", name = "Soft 400", tagline = "Pastel portrait negative",
                swatch = 0xFFF4C7B8 to 0xFFB8D4C8,
                exposure = 0.25f, temperature = 0.1f,
                channelMix = crosstalk(0.05f),
                highlightRolloff = 0.9f, bloom = 0.1f,
                contrast = -0.2f, fade = 0.07f, saturation = 0.85f,
                shadowTint = floatArrayOf(-0.01f, 0.015f, 0.02f),
                highlightTint = floatArrayOf(0.025f, 0.01f, 0.0f),
                vignette = 0.1f, grain = 0.25f,
            ),
            FilmStock(
                id = "tung800", name = "Tungsten 800", tagline = "Night cinema stock, red halation",
                swatch = 0xFF2E4A7A to 0xFFE8553A,
                temperature = -0.45f, tint = 0.05f,
                channelMix = crosstalk(0.03f),
                highlightRolloff = 0.8f, bloom = 0.25f, bloomThreshold = 0.65f,
                halation = 0.85f,
                contrast = 0.15f, fade = 0.03f, saturation = 1.05f,
                shadowTint = floatArrayOf(-0.02f, 0.01f, 0.04f),
                vignette = 0.2f, grain = 0.45f, grainSize = 1.4f,
            ),
            FilmStock(
                id = "instant", name = "Instant", tagline = "Integral instant film, faded",
                swatch = 0xFFE9DFC8 to 0xFF9C7A5B,
                exposure = 0.2f, temperature = 0.3f, tint = 0.08f,
                channelMix = crosstalk(0.06f),
                highlightRolloff = 1f, bloom = 0.15f,
                contrast = -0.35f, fade = 0.12f, saturation = 0.75f,
                shadowTint = floatArrayOf(0.0f, 0.02f, 0.03f),
                highlightTint = floatArrayOf(0.03f, 0.02f, -0.02f),
                vignette = 0.45f, grain = 0.2f, aberration = 0.001f,
            ),
            FilmStock(
                id = "dispo", name = "Throwaway", tagline = "Disposable plastic-lens snapshot",
                swatch = 0xFFF0D35A to 0xFF4F8A5B,
                exposure = 0.2f, temperature = 0.2f, tint = -0.05f,
                channelMix = crosstalk(0.05f),
                highlightRolloff = 0.5f, bloom = 0.2f,
                contrast = 0.3f, fade = 0.05f, saturation = 1.15f,
                shadowTint = floatArrayOf(-0.01f, 0.02f, 0.0f),
                aberration = 0.003f, vignette = 0.55f,
                grain = 0.6f, grainSize = 1.6f, dateStamp = true,
            ),
            FilmStock(
                id = "expired", name = "Expired", tagline = "Out-of-date film, shifted dyes, leaks",
                swatch = 0xFFD46A8C to 0xFFF2B84B,
                exposure = 0.3f, temperature = 0.15f, tint = 0.25f,
                channelMix = crosstalk(0.08f),
                highlightRolloff = 0.8f, bloom = 0.15f, halation = 0.2f,
                contrast = -0.1f, fade = 0.1f, saturation = 0.9f,
                shadowTint = floatArrayOf(0.03f, -0.01f, 0.03f),
                highlightTint = floatArrayOf(0.03f, 0.02f, -0.03f),
                vignette = 0.35f, grain = 0.5f, grainSize = 1.3f, lightLeak = 0.6f,
            ),
            FilmStock(
                id = "mono400", name = "Mono 400", tagline = "Classic black-and-white, punchy grain",
                swatch = 0xFF1E1E1E to 0xFFDADADA,
                exposure = 0.05f, mono = true,
                highlightRolloff = 0.6f, bloom = 0.08f,
                contrast = 0.4f, fade = 0.03f,
                vignette = 0.3f, grain = 0.55f, grainSize = 1.3f,
            ),
        )
    }
}
