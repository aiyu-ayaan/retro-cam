package com.aiyu.retrocam.filter.instant

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Instant : FilterProvider {
    override val order = 50
    override val stock = FilmStock(
        id = "instant", name = "Instant", tagline = "Integral instant film, faded",
        swatch = 0xFFE9DFC8 to 0xFF9C7A5B,
        exposure = 0.2f, temperature = 0.3f, tint = 0.08f,
        channelMix = FilmStock.crosstalk(0.06f),
        highlightRolloff = 1f, bloom = 0.15f,
        contrast = -0.35f, fade = 0.12f, saturation = 0.75f,
        shadowTint = floatArrayOf(0.0f, 0.02f, 0.03f),
        highlightTint = floatArrayOf(0.03f, 0.02f, -0.02f),
        vignette = 0.45f, grain = 0.2f, aberration = 0.001f,
    )
}
