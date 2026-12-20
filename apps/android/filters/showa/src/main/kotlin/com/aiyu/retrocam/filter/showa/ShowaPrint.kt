package com.aiyu.retrocam.filter.showa

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class ShowaPrint : FilterProvider {
    override val order = 65
    override val stock = FilmStock(
        id = "showa", name = "Showa Print", tagline = "Faded family-album colour print from the seventies",
        swatch = 0xFFC9826B to 0xFFE9D3A8,
        exposure = 0.15f, temperature = 0.3f, tint = 0.3f,
        channelMix = FilmStock.crosstalk(0.1f),
        slope = floatArrayOf(1.06f, 0.96f, 0.86f), offset = floatArrayOf(0.04f, 0f, 0f), power = floatArrayOf(0.95f, 1.03f, 1.1f),
        hueShift = floatArrayOf(-6f, -8f, -25f, 0f, 15f, 0f), hueSat = floatArrayOf(-0.05f, -0.2f, -0.35f, -0.3f, -0.2f, 0f),
        highlightRolloff = 1f, bloom = 0.12f,
        contrast = -0.2f, fade = 0.1f, saturation = 0.75f,
        shadowTint = floatArrayOf(0.04f, -0.01f, 0.01f), highlightTint = floatArrayOf(0.04f, 0.03f, -0.05f),
        softness = 0.55f, vignette = 0.35f,
        grain = 0.45f, grainSize = 1.6f, grainColor = 0.4f, dust = 0.5f,
    )
}
