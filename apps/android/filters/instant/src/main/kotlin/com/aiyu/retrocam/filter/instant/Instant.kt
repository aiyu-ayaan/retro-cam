package com.aiyu.retrocam.filter.instant

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Instant : FilterProvider {
    override val order = 50
    override val stock = FilmStock(
        id = "instant", name = "Instant", tagline = "Integral instant film, faded, teal greens",
        swatch = 0xFFE9DFC8 to 0xFF9C7A5B,
        exposure = 0.3f, temperature = 0.35f, tint = 0.1f,
        channelMix = FilmStock.crosstalk(0.08f),
        slope = floatArrayOf(1.03f, 1.0f, 0.92f), offset = floatArrayOf(0.03f, 0.02f, 0.0f), power = floatArrayOf(0.9f, 0.95f, 1.05f),
        hueShift = floatArrayOf(0f, 0f, 25f, 0f, -10f, 0f), hueSat = floatArrayOf(0f, -0.2f, -0.1f, 0f, -0.1f, 0f),
        highlightRolloff = 1f, bloom = 0.25f,
        contrast = -0.35f, fade = 0.16f, saturation = 0.75f,
        shadowTint = floatArrayOf(0.0f, 0.04f, 0.05f),
        highlightTint = floatArrayOf(0.05f, 0.03f, -0.03f),
        distortion = 0.2f, softness = 0.5f, vignette = 0.6f, grain = 0.35f, grainColor = 0.4f, aberration = 0.0015f,
    )
}
