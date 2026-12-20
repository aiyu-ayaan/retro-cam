package com.aiyu.retrocam.filter.gold200

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Sunny200 : FilterProvider {
    override val order = 20
    override val stock = FilmStock(
        id = "gold200", name = "Sunny 200", tagline = "Warm consumer colour negative",
        swatch = 0xFFF2B84B to 0xFFE8553A,
        exposure = 0.1f, temperature = 0.35f, tint = 0.05f,
        channelMix = FilmStock.crosstalk(0.04f),
        highlightRolloff = 0.7f, bloom = 0.12f, halation = 0.15f,
        contrast = 0.2f, fade = 0.04f, saturation = 1.1f,
        shadowTint = floatArrayOf(0.02f, 0.0f, -0.02f),
        highlightTint = floatArrayOf(0.03f, 0.015f, -0.03f),
        vignette = 0.25f, grain = 0.35f, grainSize = 1.2f,
    )
}
