package com.aiyu.retrocam.filter.natsu

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Natsu99 : FilterProvider {
    override val order = 7
    override val stock = FilmStock(
        id = "natsu", name = "Natsu '99", tagline = "Overexposed summer film, airy pastels, soft glow",
        swatch = 0xFFBFE3E0 to 0xFFF6E7C8,
        exposure = 0.55f, temperature = -0.08f, tint = -0.05f,
        channelMix = FilmStock.crosstalk(0.06f),
        slope = floatArrayOf(0.97f, 1f, 1.03f), offset = floatArrayOf(0f, 0.02f, 0.035f), power = floatArrayOf(1f, 0.95f, 0.92f),
        hueShift = floatArrayOf(-4f, 6f, 18f, 0f, -10f, 0f), hueSat = floatArrayOf(0f, -0.15f, -0.1f, 0.1f, -0.05f, 0f),
        highlightRolloff = 1f, bloom = 0.3f, bloomThreshold = 0.6f, halation = 0.4f,
        contrast = -0.2f, fade = 0.07f, saturation = 0.92f,
        shadowTint = floatArrayOf(-0.03f, 0.03f, 0.04f), highlightTint = floatArrayOf(0.02f, 0.01f, 0f),
        softness = 0.5f, vignette = 0.1f,
        grain = 0.55f, grainSize = 1.4f, grainColor = 0.5f, dust = 0.2f,
    )
}
