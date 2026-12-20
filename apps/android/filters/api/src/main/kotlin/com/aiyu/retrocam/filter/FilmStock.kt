package com.aiyu.retrocam.filter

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
    // Per-channel film curve (ASC CDL: out = (in·slope + offset)^power), display space. Unequal channels give
    // film's colour crossovers: warm shadows with cool highlights and the like.
    val slope: FloatArray = ONE,
    val offset: FloatArray = ZERO,
    val power: FloatArray = ONE,
    /** Hue bands red, yellow, green, cyan, blue, magenta: hue shift in degrees and saturation change (-1 .. +1). */
    val hueShift: FloatArray = ZERO6,
    val hueSat: FloatArray = ZERO6,
    // Tone and colour, in display space.
    val contrast: Float = 0f,          // -1 flat .. +1 S-curve
    val fade: Float = 0f,              // black lift, 0 .. 0.25
    val saturation: Float = 1f,
    val shadowTint: FloatArray = ZERO,
    val highlightTint: FloatArray = ZERO,
    val mono: Boolean = false,
    // Optics and sensor.
    val softness: Float = 0f,          // 0 .. 1 detail loss: small sensors, cheap lenses, low native resolution
    val sharpen: Float = 0f,           // CCD-era in-camera sharpening halo
    val aberration: Float = 0f,        // lateral chromatic aberration, fraction of frame
    val vignette: Float = 0f,
    val distortion: Float = 0f,        // barrel distortion of a cheap wide lens (0 .. 1), edges cropped away
    // Noise.
    val grain: Float = 0f,             // luminance-weighted film grain
    val grainSize: Float = 1f,         // relative grain size (1 = fine)
    val grainColor: Float = 0f,        // 0 mono grain .. 1 independent per dye layer
    val chromaNoise: Float = 0f,       // per-channel sensor noise (CCD)
    // Sensor and in-camera processing.
    val jpeg: Float = 0f,              // 8x8 block smoothing + 4:2:0 chroma bleed of an early in-camera JPEG
    val hotspot: Float = 0f,           // on-camera flash: bright centre, falling off fast
    val smear: Float = 0f,             // CCD vertical smear: bright lights bleed a streak up and down their column
    // Extras.
    val lightLeak: Float = 0f,
    val dust: Float = 0f,              // white specks and hairs of a scanned negative (0 .. 1)
    val dateStamp: Boolean = false,
) {
    companion object {
        val IDENTITY = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        val ZERO = floatArrayOf(0f, 0f, 0f)
        val ONE = floatArrayOf(1f, 1f, 1f)
        val ZERO6 = FloatArray(6)

        /** Mild crosstalk: each channel borrows a little of its neighbours. */
        fun crosstalk(k: Float) = floatArrayOf(
            1f - 2 * k, k, k,
            k, 1f - 2 * k, k,
            k, k, 1f - 2 * k,
        )
    }
}
