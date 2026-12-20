package com.aiyu.retrocam.filter.soft400

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Soft400 : FilterProvider {
    override val order = 30
    override val stock = FilmStock(
        id = "soft400", name = "Soft 400", tagline = "Pastel portrait negative",
        swatch = 0xFFF4C7B8 to 0xFFB8D4C8,
        exposure = 0.25f, temperature = 0.1f,
        channelMix = FilmStock.crosstalk(0.05f),
        highlightRolloff = 0.9f, bloom = 0.1f,
        contrast = -0.2f, fade = 0.07f, saturation = 0.85f,
        shadowTint = floatArrayOf(-0.01f, 0.015f, 0.02f),
        highlightTint = floatArrayOf(0.025f, 0.01f, 0.0f),
        vignette = 0.1f, grain = 0.25f,
    )
}
