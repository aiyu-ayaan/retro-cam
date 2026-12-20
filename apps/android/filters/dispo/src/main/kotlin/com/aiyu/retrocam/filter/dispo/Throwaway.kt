package com.aiyu.retrocam.filter.dispo

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Throwaway : FilterProvider {
    override val order = 60
    override val stock = FilmStock(
        id = "dispo", name = "Throwaway", tagline = "Disposable plastic-lens snapshot",
        swatch = 0xFFF0D35A to 0xFF4F8A5B,
        exposure = 0.3f, temperature = 0.3f, tint = -0.06f,
        channelMix = FilmStock.crosstalk(0.07f),
        slope = floatArrayOf(1.05f, 1.02f, 0.9f), offset = floatArrayOf(0.01f, 0.01f, 0.0f),
        hueShift = floatArrayOf(3f, 0f, -12f, 0f, -6f, 0f), hueSat = floatArrayOf(0.2f, 0.15f, 0.2f, 0f, 0f, 0f),
        highlightRolloff = 0.6f, bloom = 0.3f, bloomThreshold = 0.6f,
        contrast = 0.4f, fade = 0.07f, saturation = 1.2f,
        shadowTint = floatArrayOf(-0.02f, 0.04f, 0.0f),
        distortion = 0.5f, softness = 0.5f, aberration = 0.005f, vignette = 0.75f,
        grain = 0.9f, grainSize = 2f, grainColor = 0.6f, dateStamp = true,
    )
}
