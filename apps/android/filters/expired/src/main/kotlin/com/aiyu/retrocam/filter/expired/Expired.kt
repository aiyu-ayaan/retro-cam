package com.aiyu.retrocam.filter.expired

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Expired : FilterProvider {
    override val order = 70
    override val stock = FilmStock(
        id = "expired", name = "Expired", tagline = "Out-of-date film, shifted dyes, leaks",
        swatch = 0xFFD46A8C to 0xFFF2B84B,
        exposure = 0.35f, temperature = 0.2f, tint = 0.15f,
        channelMix = FilmStock.crosstalk(0.12f),
        slope = floatArrayOf(1.08f, 0.94f, 1.02f), offset = floatArrayOf(0.03f, -0.01f, 0.03f),
        hueShift = floatArrayOf(-10f, 0f, 30f, 0f, 0f, 0f), hueSat = floatArrayOf(0f, -0.1f, -0.2f, 0f, 0f, 0.2f),
        highlightRolloff = 0.9f, bloom = 0.2f, halation = 0.5f,
        contrast = -0.15f, fade = 0.12f, saturation = 0.85f,
        shadowTint = floatArrayOf(0.04f, -0.01f, 0.05f), highlightTint = floatArrayOf(0.05f, 0.03f, -0.05f),
        softness = 0.45f, vignette = 0.45f,
        grain = 0.65f, grainSize = 1.7f, grainColor = 0.8f, lightLeak = 0.9f, dust = 0.5f,
    )
}
