package com.aiyu.retrocam.filter.dispo

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Throwaway : FilterProvider {
    override val order = 60
    override val stock = FilmStock(
        id = "dispo", name = "Throwaway", tagline = "27-shot disposable: plastic lens, flash falloff",
        swatch = 0xFFF0D35A to 0xFF4F8A5B,
        exposure = 0.2f, temperature = 0.05f, tint = -0.05f,
        channelMix = FilmStock.crosstalk(0.06f),
        offset = floatArrayOf(0f, 0.01f, 0.02f), power = floatArrayOf(1f, 0.98f, 1f),
        hueShift = floatArrayOf(-5f, 4f, 12f, 0f, -6f, 0f), hueSat = floatArrayOf(0.15f, 0f, 0.05f, 0.1f, 0f, 0f),
        highlightRolloff = 0.6f, bloom = 0.2f, bloomThreshold = 0.7f, halation = 0.3f,
        contrast = 0.35f, fade = 0.03f, saturation = 1.1f,
        shadowTint = floatArrayOf(-0.02f, 0.02f, 0.02f),
        hotspot = 0.25f, distortion = 0.4f, softness = 0.55f, aberration = 0.004f, vignette = 0.6f,
        grain = 0.75f, grainSize = 1.6f, grainColor = 0.6f, dust = 0.35f, dateStamp = true,
    )
}
