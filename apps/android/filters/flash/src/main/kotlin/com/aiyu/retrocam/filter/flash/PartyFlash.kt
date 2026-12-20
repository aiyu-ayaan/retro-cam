package com.aiyu.retrocam.filter.flash

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class PartyFlash : FilterProvider {
    override val order = 15
    override val stock = FilmStock(
        id = "flash", name = "Party Flash", tagline = "On-camera flash at night, bright faces, black corners",
        swatch = 0xFFFFF4E0 to 0xFF141414,
        exposure = 0.15f, temperature = 0.25f,
        slope = floatArrayOf(1.05f, 1.0f, 0.94f), offset = floatArrayOf(0.0f, 0.0f, 0.015f), power = floatArrayOf(0.98f, 1.0f, 1.04f),
        hueShift = floatArrayOf(4f, 0f, -6f, -8f, -10f, 0f), hueSat = floatArrayOf(0.15f, 0.1f, 0f, 0.15f, 0.15f, 0f),
        highlightRolloff = 0.2f, bloom = 0.3f, bloomThreshold = 0.7f,
        contrast = 0.45f, saturation = 1.15f,
        shadowTint = floatArrayOf(-0.02f, 0.01f, 0.05f),
        smear = 0.5f, distortion = 0.25f, softness = 0.35f, sharpen = 0.8f, vignette = 0.85f, hotspot = 0.9f,
        jpeg = 0.5f, chromaNoise = 0.5f, grain = 0.2f, dateStamp = true,
    )
}
