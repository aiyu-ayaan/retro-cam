package com.aiyu.retrocam.filter.vga

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Phone2004 : FilterProvider {
    override val order = 17
    override val stock = FilmStock(
        id = "vga", name = "Phone 2004", tagline = "VGA camera phone, mushy and green",
        swatch = 0xFF6E8B5A to 0xFFC9D6B8,
        exposure = 0.1f, temperature = -0.15f, tint = -0.15f,
        slope = floatArrayOf(0.98f, 1.02f, 0.96f), power = floatArrayOf(1f, 0.95f, 1.05f),
        hueSat = floatArrayOf(-0.1f, 0f, 0.1f, 0f, -0.1f, 0f),
        highlightRolloff = 0f, bloom = 0.2f, bloomThreshold = 0.75f,
        contrast = 0.2f, saturation = 0.85f,
        smear = 0.4f, distortion = 0.3f, softness = 0.9f, sharpen = 0.6f, aberration = 0.003f, vignette = 0.3f,
        jpeg = 1f, chromaNoise = 1f, grain = 0.12f,
    )
}
