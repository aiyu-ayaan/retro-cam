package com.aiyu.retrocam.filter.ccd03

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Ccd03 : FilterProvider {
    override val order = 10
    override val stock = FilmStock(
        id = "ccd03", name = "CCD '03", tagline = "Early-2000s pocket digicam",
        swatch = 0xFF7FB3D5 to 0xFFE8EEF2,
        exposure = 0.15f, temperature = -0.25f, tint = -0.1f,
        highlightRolloff = 0f, bloom = 0.35f, bloomThreshold = 0.7f,
        contrast = 0.25f, saturation = 1.12f,
        shadowTint = floatArrayOf(-0.01f, 0.02f, 0.03f),
        sharpen = 0.8f, aberration = 0.0015f, vignette = 0.15f,
        chromaNoise = 0.35f, grain = 0.1f, dateStamp = true,
    )
}
