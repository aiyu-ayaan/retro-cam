package com.aiyu.retrocam.filter.gold200

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Sunny200 : FilterProvider {
    override val order = 20
    override val stock = FilmStock(
        id = "gold200", name = "Sunny 200", tagline = "Warm consumer colour negative",
        swatch = 0xFFF2B84B to 0xFFE8553A,
        exposure = 0.15f, temperature = 0.5f, tint = 0.08f,
        channelMix = FilmStock.crosstalk(0.06f),
        highlightRolloff = 0.8f, bloom = 0.2f, halation = 0.35f,
        contrast = 0.25f, fade = 0.06f, saturation = 1.2f,
        shadowTint = floatArrayOf(0.03f, 0.0f, -0.03f),
        highlightTint = floatArrayOf(0.05f, 0.025f, -0.04f),
        softness = 0.15f, vignette = 0.35f, grain = 0.7f, grainSize = 1.6f,
    )
}
