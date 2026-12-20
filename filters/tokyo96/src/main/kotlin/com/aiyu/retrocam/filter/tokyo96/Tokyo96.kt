package com.aiyu.retrocam.filter.tokyo96

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Tokyo96 : FilterProvider {
    override val order = 5
    override val stock = FilmStock(
        id = "tokyo96", name = "Tokyo '96", tagline = "Nineties consumer 400 film, minilab scan, teal shadows",
        swatch = 0xFF3E8C84 to 0xFFF2B6C1,
        exposure = 0.25f, temperature = -0.05f, tint = -0.06f,
        channelMix = FilmStock.crosstalk(0.05f),
        slope = floatArrayOf(0.98f, 1f, 1.02f), offset = floatArrayOf(0f, 0.015f, 0.025f), power = floatArrayOf(1f, 0.98f, 1f),
        hueShift = floatArrayOf(-6f, 4f, 14f, 0f, -8f, 0f), hueSat = floatArrayOf(0.15f, -0.05f, 0.05f, 0.1f, 0f, 0f),
        highlightRolloff = 0.85f, bloom = 0.12f, halation = 0.3f,
        contrast = 0.18f, fade = 0.035f, saturation = 1.1f,
        shadowTint = floatArrayOf(-0.02f, 0.025f, 0.03f), highlightTint = floatArrayOf(0.025f, 0f, 0.012f),
        softness = 0.45f, vignette = 0.2f,
        grain = 0.6f, grainSize = 1.3f, grainColor = 0.5f, dust = 0.3f, dateStamp = true,
    )
}
