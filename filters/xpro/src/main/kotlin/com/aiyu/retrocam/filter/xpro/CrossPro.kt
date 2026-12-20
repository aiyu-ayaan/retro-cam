package com.aiyu.retrocam.filter.xpro

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class CrossPro : FilterProvider {
    override val order = 75
    override val stock = FilmStock(
        id = "xpro", name = "X-Pro", tagline = "Slide film in negative chemistry, acid colour",
        swatch = 0xFFC7E04A to 0xFF2A5CC9,
        exposure = 0.1f,
        slope = floatArrayOf(0.95f, 1.03f, 0.85f), offset = floatArrayOf(0f, 0.01f, 0.04f), power = floatArrayOf(1.15f, 0.95f, 1.2f),
        hueSat = floatArrayOf(0.1f, 0.3f, 0.2f, 0f, 0f, 0f),
        highlightRolloff = 0.4f, bloom = 0.15f,
        contrast = 0.5f, saturation = 1.2f,
        shadowTint = floatArrayOf(-0.03f, 0f, 0.08f), highlightTint = floatArrayOf(0.03f, 0.05f, -0.06f),
        softness = 0.2f, vignette = 0.5f,
        grain = 0.35f, grainColor = 0.5f,
    )
}
