package com.aiyu.retrocam.filter.mono400

import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.FilterProvider

class Mono400 : FilterProvider {
    override val order = 80
    override val stock = FilmStock(
        id = "mono400", name = "Mono 400", tagline = "Classic black-and-white, punchy grain",
        swatch = 0xFF1E1E1E to 0xFFDADADA,
        exposure = 0.05f, mono = true,
        highlightRolloff = 0.6f, bloom = 0.08f,
        contrast = 0.4f, fade = 0.03f,
        vignette = 0.3f, grain = 0.55f, grainSize = 1.3f,
    )
}
