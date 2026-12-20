package com.aiyu.retrocam.filter.sepia

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class SepiaPrint : FilterProvider {
    override val order = 85
    override val stock = FilmStock(
        id = "sepia", name = "Sepia Print", tagline = "Toned silver print from a family album",
        swatch = 0xFF704A2B to 0xFFE6D2B0,
        exposure = 0.15f, mono = true,
        highlightRolloff = 1f, bloom = 0.15f,
        contrast = 0.25f, fade = 0.1f,
        shadowTint = floatArrayOf(0.04f, 0.01f, -0.04f),
        highlightTint = floatArrayOf(0.06f, 0.03f, -0.04f),
        softness = 0.35f, vignette = 0.55f, grain = 0.6f, grainSize = 1.5f,
    )
}
