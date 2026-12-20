package com.aiyu.retrocam.filter.cine50

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class DaylightCine : FilterProvider {
    override val order = 45
    override val stock = FilmStock(
        id = "cine50", name = "Daylight Cine", tagline = "Low-contrast cinema negative, teal and orange",
        swatch = 0xFF2F6F73 to 0xFFE39A5B,
        exposure = 0.1f, temperature = 0.08f,
        channelMix = FilmStock.crosstalk(0.04f),
        slope = floatArrayOf(1.04f, 1f, 0.94f), offset = floatArrayOf(0f, 0.005f, 0.02f), power = floatArrayOf(1.1f, 1.05f, 0.95f),
        hueShift = floatArrayOf(6f, 4f, -15f, -4f, -15f, 0f), hueSat = floatArrayOf(0.1f, 0f, -0.3f, 0.1f, -0.05f, -0.2f),
        highlightRolloff = 1f, bloom = 0.15f, halation = 0.45f,
        contrast = -0.1f, fade = 0.03f, saturation = 0.95f,
        softness = 0.25f, vignette = 0.2f,
        grain = 0.3f, grainSize = 1.2f, grainColor = 0.6f,
    )
}
