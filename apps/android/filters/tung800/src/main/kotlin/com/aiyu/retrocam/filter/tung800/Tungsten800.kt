package com.aiyu.retrocam.filter.tung800

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Tungsten800 : FilterProvider {
    override val order = 40
    override val stock = FilmStock(
        id = "tung800", name = "Tungsten 800", tagline = "Night cinema stock, red halation",
        swatch = 0xFF2E4A7A to 0xFFE8553A,
        temperature = -0.45f, tint = 0.05f,
        channelMix = FilmStock.crosstalk(0.03f),
        highlightRolloff = 0.8f, bloom = 0.25f, bloomThreshold = 0.65f,
        halation = 0.85f,
        contrast = 0.15f, fade = 0.03f, saturation = 1.05f,
        shadowTint = floatArrayOf(-0.02f, 0.01f, 0.04f),
        vignette = 0.2f, grain = 0.45f, grainSize = 1.4f,
    )
}
