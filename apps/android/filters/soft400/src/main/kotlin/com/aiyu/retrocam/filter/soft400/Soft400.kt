package com.aiyu.retrocam.filter.soft400

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Soft400 : FilterProvider {
    override val order = 30
    override val stock = FilmStock(
        id = "soft400", name = "Soft 400", tagline = "Pastel portrait negative",
        swatch = 0xFFF4C7B8 to 0xFFB8D4C8,
        exposure = 0.35f, temperature = 0.15f,
        channelMix = FilmStock.crosstalk(0.07f),
        highlightRolloff = 1f, bloom = 0.2f,
        contrast = -0.25f, fade = 0.1f, saturation = 0.8f,
        shadowTint = floatArrayOf(-0.02f, 0.03f, 0.04f),
        highlightTint = floatArrayOf(0.04f, 0.02f, 0.0f),
        softness = 0.3f, vignette = 0.2f, grain = 0.5f, grainSize = 1.4f,
    )
}
