package com.aiyu.retrocam.filter.ccd03

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Ccd03 : FilterProvider {
    override val order = 10
    override val stock = FilmStock(
        id = "ccd03", name = "CCD '03", tagline = "Early-2000s pocket digicam, cyan skies, hard clip",
        swatch = 0xFF7FB3D5 to 0xFFE8EEF2,
        exposure = 0.3f, temperature = -0.3f, tint = -0.08f,
        slope = floatArrayOf(0.96f, 1.0f, 1.08f), offset = floatArrayOf(-0.01f, 0.0f, 0.02f), power = floatArrayOf(1.05f, 1.0f, 0.94f),
        hueShift = floatArrayOf(0f, -4f, -6f, -6f, -12f, 0f), hueSat = floatArrayOf(0.1f, 0.1f, 0.25f, 0.25f, 0.3f, 0f),
        highlightRolloff = 0f, bloom = 0.22f, bloomThreshold = 0.75f,
        contrast = 0.35f, saturation = 1.15f,
        shadowTint = floatArrayOf(-0.02f, 0.02f, 0.05f),
        smear = 0.6f, distortion = 0.2f, softness = 0.4f, sharpen = 1.0f, aberration = 0.002f, vignette = 0.22f,
        jpeg = 0.4f, chromaNoise = 0.8f, grain = 0.12f, dateStamp = true,
    )
}
