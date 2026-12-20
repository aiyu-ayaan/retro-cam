package com.aiyu.retrocam.filter.dispo

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Throwaway : FilterProvider {
    override val order = 60
    override val stock = FilmStock(
        id = "dispo", name = "Throwaway", tagline = "Disposable plastic-lens snapshot",
        swatch = 0xFFF0D35A to 0xFF4F8A5B,
        exposure = 0.2f, temperature = 0.2f, tint = -0.05f,
        channelMix = FilmStock.crosstalk(0.05f),
        highlightRolloff = 0.5f, bloom = 0.2f,
        contrast = 0.3f, fade = 0.05f, saturation = 1.15f,
        shadowTint = floatArrayOf(-0.01f, 0.02f, 0.0f),
        aberration = 0.003f, vignette = 0.55f,
        grain = 0.6f, grainSize = 1.6f, dateStamp = true,
    )
}
