package com.aiyu.retrocam.filter.instant

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Instant : FilterProvider {
    override val order = 50
    override val stock = FilmStock(
        id = "instant", name = "Instant", tagline = "Integral instant film, faded",
        swatch = 0xFFE9DFC8 to 0xFF9C7A5B,
        exposure = 0.3f, temperature = 0.4f, tint = 0.12f,
        channelMix = FilmStock.crosstalk(0.08f),
        highlightRolloff = 1f, bloom = 0.25f,
        contrast = -0.4f, fade = 0.18f, saturation = 0.7f,
        shadowTint = floatArrayOf(0.0f, 0.04f, 0.05f),
        highlightTint = floatArrayOf(0.05f, 0.03f, -0.03f),
        softness = 0.5f, vignette = 0.6f, grain = 0.35f, aberration = 0.0015f,
    )
}
