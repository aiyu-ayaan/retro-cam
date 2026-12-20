package com.aiyu.retrocam.filter.ccd03

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Ccd03 : FilterProvider {
    override val order = 10
    override val stock = FilmStock(
        id = "ccd03", name = "CCD '03", tagline = "Early-2000s pocket digicam, cyan skies, hard clip",
        swatch = 0xFF7FB3D5 to 0xFFE8EEF2,
        exposure = 0.1f, temperature = -0.18f, tint = -0.04f,
        slope = floatArrayOf(0.97f, 1f, 1.05f), offset = floatArrayOf(0f, 0f, 0.015f), power = floatArrayOf(1.03f, 1f, 0.96f),
        hueShift = floatArrayOf(-3f, -4f, -6f, -6f, -10f, 0f), hueSat = floatArrayOf(0.15f, 0.1f, 0.25f, 0.3f, 0.35f, 0f),
        highlightRolloff = 0f, bloom = 0.12f, bloomThreshold = 0.85f,
        contrast = 0.3f, saturation = 1.2f,
        shadowTint = floatArrayOf(-0.01f, 0.01f, 0.03f),
        smear = 0.4f, distortion = 0.15f, softness = 0.35f, sharpen = 1f, aberration = 0.0025f, vignette = 0.15f,
        jpeg = 0.35f, chromaNoise = 0.6f, grain = 0.08f, dateStamp = true,
    )
}
