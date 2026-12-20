package com.aiyu.retrocam.filter.flash

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class PartyFlash : FilterProvider {
    override val order = 15
    override val stock = FilmStock(
        id = "flash", name = "Party Flash", tagline = "On-camera flash at night, bright faces, black corners",
        swatch = 0xFFFFF4E0 to 0xFF141414,
        exposure = 0.1f, temperature = 0.12f,
        slope = floatArrayOf(1.04f, 1f, 0.95f), offset = floatArrayOf(0f, 0f, 0.015f), power = floatArrayOf(0.98f, 1f, 1.04f),
        hueShift = floatArrayOf(4f, 0f, -6f, -8f, -10f, 0f), hueSat = floatArrayOf(0.15f, 0.1f, 0f, 0.15f, 0.15f, 0f),
        highlightRolloff = 0.1f, bloom = 0.15f, bloomThreshold = 0.8f,
        contrast = 0.45f, saturation = 1.15f,
        shadowTint = floatArrayOf(-0.02f, 0f, 0.04f),
        hotspot = 0.5f, smear = 0.3f, distortion = 0.2f, softness = 0.35f, sharpen = 0.8f, vignette = 0.55f,
        jpeg = 0.45f, chromaNoise = 0.6f, grain = 0.1f, dateStamp = true,
    )
}
