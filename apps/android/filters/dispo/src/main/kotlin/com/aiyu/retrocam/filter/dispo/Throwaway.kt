package com.aiyu.retrocam.filter.dispo

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Throwaway : FilterProvider {
    override val order = 60
    override val stock = FilmStock(
        id = "dispo", name = "Throwaway", tagline = "Disposable plastic-lens snapshot",
        swatch = 0xFFF0D35A to 0xFF4F8A5B,
        exposure = 0.3f, temperature = 0.3f, tint = -0.08f,
        channelMix = FilmStock.crosstalk(0.07f),
        highlightRolloff = 0.6f, bloom = 0.3f,
        contrast = 0.4f, fade = 0.07f, saturation = 1.3f,
        shadowTint = floatArrayOf(-0.02f, 0.04f, 0.0f),
        softness = 0.5f, aberration = 0.005f, vignette = 0.75f,
        grain = 0.9f, grainSize = 2f, dateStamp = true,
    )
}
