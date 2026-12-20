package com.aiyu.retrocam.filter.expired

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Expired : FilterProvider {
    override val order = 70
    override val stock = FilmStock(
        id = "expired", name = "Expired", tagline = "Out-of-date film, shifted dyes, leaks",
        swatch = 0xFFD46A8C to 0xFFF2B84B,
        exposure = 0.4f, temperature = 0.2f, tint = 0.4f,
        channelMix = FilmStock.crosstalk(0.12f),
        highlightRolloff = 0.9f, bloom = 0.2f, halation = 0.4f,
        contrast = -0.15f, fade = 0.15f, saturation = 0.85f,
        shadowTint = floatArrayOf(0.05f, -0.02f, 0.05f),
        highlightTint = floatArrayOf(0.05f, 0.03f, -0.05f),
        softness = 0.3f, vignette = 0.45f, grain = 0.8f, grainSize = 1.7f, lightLeak = 1f,
    )
}
