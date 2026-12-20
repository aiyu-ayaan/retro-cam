package com.aiyu.retrocam.filter.ccd03

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Ccd03 : FilterProvider {
    override val order = 10
    override val stock = FilmStock(
        id = "ccd03", name = "CCD '03", tagline = "Early-2000s pocket digicam",
        swatch = 0xFF7FB3D5 to 0xFFE8EEF2,
        exposure = 0.3f, temperature = -0.35f, tint = -0.1f,
        highlightRolloff = 0f, bloom = 0.5f, bloomThreshold = 0.6f,
        contrast = 0.35f, saturation = 1.25f,
        shadowTint = floatArrayOf(-0.02f, 0.02f, 0.05f),
        highlightTint = floatArrayOf(0.0f, 0.02f, 0.03f),
        softness = 0.6f, sharpen = 1.4f, aberration = 0.002f, vignette = 0.25f,
        chromaNoise = 0.8f, grain = 0.15f, dateStamp = true,
    )
}
