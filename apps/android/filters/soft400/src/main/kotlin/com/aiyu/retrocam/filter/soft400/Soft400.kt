package com.aiyu.retrocam.filter.soft400

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Soft400 : FilterProvider {
    override val order = 30
    override val stock = FilmStock(
        id = "soft400", name = "Soft 400", tagline = "Pastel portrait negative, kind to skin",
        swatch = 0xFFF4C7B8 to 0xFFB8D4C8,
        exposure = 0.35f, temperature = 0.12f,
        channelMix = FilmStock.crosstalk(0.07f),
        slope = floatArrayOf(1.02f, 1f, 0.97f), offset = floatArrayOf(0.015f, 0.015f, 0.02f), power = floatArrayOf(0.95f, 0.95f, 0.95f),
        hueShift = floatArrayOf(4f, 0f, -10f, -6f, -12f, 0f), hueSat = floatArrayOf(-0.1f, -0.1f, -0.25f, -0.1f, -0.2f, -0.1f),
        highlightRolloff = 1f, bloom = 0.2f, halation = 0.2f,
        contrast = -0.2f, fade = 0.06f, saturation = 0.9f,
        shadowTint = floatArrayOf(-0.02f, 0.03f, 0.04f), highlightTint = floatArrayOf(0.04f, 0.02f, 0f),
        softness = 0.4f, vignette = 0.2f,
        grain = 0.4f, grainSize = 1.3f, grainColor = 0.6f,
    )
}
