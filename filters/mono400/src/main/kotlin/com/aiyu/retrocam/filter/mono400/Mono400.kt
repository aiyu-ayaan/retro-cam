package com.aiyu.retrocam.filter.mono400

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Mono400 : FilterProvider {
    override val order = 80
    override val stock = FilmStock(
        id = "mono400", name = "Mono 400", tagline = "Classic black-and-white, punchy grain",
        swatch = 0xFF1E1E1E to 0xFFDADADA,
        exposure = 0.1f,
        highlightRolloff = 0.7f, bloom = 0.1f,
        contrast = 0.6f, fade = 0.04f, mono = true,
        softness = 0.3f, vignette = 0.4f,
        grain = 0.7f, grainSize = 1.6f, dust = 0.3f,
    )
}
