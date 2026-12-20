package com.aiyu.retrocam.filter.gold200

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Sunny200 : FilterProvider {
    override val order = 20
    override val stock = FilmStock(
        id = "gold200", name = "Sunny 200", tagline = "Warm consumer colour negative",
        swatch = 0xFFF2B84B to 0xFFE8553A,
        exposure = 0.15f, temperature = 0.25f, tint = 0.05f,
        channelMix = FilmStock.crosstalk(0.06f),
        slope = floatArrayOf(1.05f, 1.0f, 0.93f), offset = floatArrayOf(0.02f, 0.01f, -0.01f), power = floatArrayOf(0.95f, 1.0f, 1.08f),
        hueShift = floatArrayOf(5f, 0f, -15f, -6f, -8f, 0f), hueSat = floatArrayOf(0.1f, 0.2f, -0.1f, -0.1f, -0.15f, 0f),
        highlightRolloff = 0.8f, bloom = 0.2f, halation = 0.35f,
        contrast = 0.22f, fade = 0.05f, saturation = 1.15f,
        shadowTint = floatArrayOf(0.03f, 0.0f, -0.03f),
        highlightTint = floatArrayOf(0.04f, 0.02f, -0.03f),
        softness = 0.15f, vignette = 0.35f, grain = 0.7f, grainSize = 1.6f, grainColor = 0.5f,
    )
}
