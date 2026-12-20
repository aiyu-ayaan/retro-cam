package com.aiyu.retrocam.filter

import java.util.ServiceLoader

/**
 * One filter module's entry point. Each look lives in its own module under `apps/android/filters/<id>/`
 * and lists its provider in `META-INF/services/com.aiyu.retrocam.filter.FilterProvider`.
 * Settings and the app pick up every folder in `filters/` on their own, so a new look needs no edit elsewhere.
 */
interface FilterProvider {
    val stock: FilmStock

    /** Position in the picker, lowest first. Built-in looks use steps of 10 so new ones can slot between. */
    val order: Int get() = 1000

    /**
     * Optional effect of this look's own, for what the shared [FilmStock] parameters can't express
     * (e.g. JPEG block artefacts, Bayer re-mosaic). GLSL ES 1.00 fragment shader that runs after the shared
     * final pass, on preview and capture alike, so the two still match. Contract (docs/05 "Filter modules"):
     * `uniform sampler2D uTex; uniform vec2 uRes; uniform float uStrength; uniform float uSeed; varying vec2 vUV;`
     * Null = the shared pipeline alone, which every built-in look uses.
     */
    val extraPass: String? get() = null
}

/** A look as the pipeline and UI see it: the shared parameters plus its optional extra pass. */
data class Filter(val stock: FilmStock, val extraPass: String? = null)

object Filters {
    /** Every installed look, in picker order. Loaded once. */
    val all: List<Filter> by lazy {
        // This exact call shape lets R8 inline the service list in release builds.
        ServiceLoader.load(FilterProvider::class.java, FilterProvider::class.java.classLoader)
            .sortedWith(compareBy<FilterProvider> { it.order }.thenBy { it.stock.id })
            .map { Filter(it.stock, it.extraPass) }
            .also { filters ->
                val dupes = filters.groupBy { it.stock.id }.filterValues { it.size > 1 }.keys
                check(dupes.isEmpty()) { "Duplicate filter ids: $dupes" }
            }
    }
}
