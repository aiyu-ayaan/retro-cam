package com.aiyu.retrocam.filter.tung800

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Tungsten800 : FilterProvider {
    override val order = 40
    override val stock = FilmStock(
        id = "tung800", name = "Tungsten 800", tagline = "Night cinema stock, red halation",
        swatch = 0xFF2E4A7A to 0xFFE8553A,
        exposure = 0.1f, temperature = -0.5f, tint = 0.06f,
        channelMix = FilmStock.crosstalk(0.05f),
        slope = floatArrayOf(0.94f, 1f, 1.1f), offset = floatArrayOf(-0.01f, 0f, 0.02f),
        hueShift = floatArrayOf(0f, 4f, 0f, -6f, -15f, 0f), hueSat = floatArrayOf(0.15f, 0f, -0.1f, 0.1f, 0.1f, 0f),
        highlightRolloff = 0.9f, bloom = 0.35f, bloomThreshold = 0.55f, halation = 1f, halationColor = floatArrayOf(1.2f, 0.1f, 0.04f),
        contrast = 0.2f, fade = 0.04f, saturation = 1.05f,
        shadowTint = floatArrayOf(-0.03f, 0.02f, 0.07f),
        softness = 0.35f, vignette = 0.3f,
        grain = 0.6f, grainSize = 1.6f, grainColor = 0.7f,
    )
}
