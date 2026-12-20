package com.aiyu.retrocam.filter.slide64

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Slide64 : FilterProvider {
    override val order = 47
    override val stock = FilmStock(
        id = "slide64", name = "Slide 64", tagline = "Old reversal film, deep reds, inky shadows",
        swatch = 0xFFB3242B to 0xFF1F3F8A,
        exposure = -0.1f,
        slope = floatArrayOf(1.05f, 0.98f, 0.95f), power = floatArrayOf(1.05f, 1.1f, 1.15f),
        hueShift = floatArrayOf(-4f, 0f, -8f, 0f, 6f, 0f), hueSat = floatArrayOf(0.1f, 0.1f, -0.1f, 0f, 0.2f, 0f),
        highlightRolloff = 0.5f, bloom = 0.1f,
        contrast = 0.5f, saturation = 1.15f,
        softness = 0.2f, vignette = 0.3f,
        grain = 0.22f, grainColor = 0.4f,
    )
}
