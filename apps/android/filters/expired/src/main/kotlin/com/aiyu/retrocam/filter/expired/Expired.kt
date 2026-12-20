package com.aiyu.retrocam.filter.expired

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Expired : FilterProvider {
    override val order = 70
    override val stock = FilmStock(
        id = "expired", name = "Expired", tagline = "Out-of-date film, shifted dyes, leaks",
        swatch = 0xFFD46A8C to 0xFFF2B84B,
        exposure = 0.3f, temperature = 0.15f, tint = 0.25f,
        channelMix = FilmStock.crosstalk(0.08f),
        highlightRolloff = 0.8f, bloom = 0.15f, halation = 0.2f,
        contrast = -0.1f, fade = 0.1f, saturation = 0.9f,
        shadowTint = floatArrayOf(0.03f, -0.01f, 0.03f),
        highlightTint = floatArrayOf(0.03f, 0.02f, -0.03f),
        vignette = 0.35f, grain = 0.5f, grainSize = 1.3f, lightLeak = 0.6f,
    )
}
