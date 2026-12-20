package com.aiyu.retrocam.core.gl

import android.opengl.GLES11Ext
import android.opengl.GLES30
import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.Filter
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The film look as GL passes (docs/05): bright pass into a small buffer, two H+V blurs, then the final pass,
 * plus the look's optional extra pass. The same object renders the live preview and full-size captures.
 * Create, use and [release] it on one GL thread with a current context.
 */
internal class FilmPipeline {
    private class Program(val id: Int) {
        private val locations = HashMap<String, Int>()
        fun loc(name: String) = locations.getOrPut(name) { GLES30.glGetUniformLocation(id, name) }
    }

    private val brightOes = Program(GlUtil.program(Shaders.VERTEX, Shaders.variant(Shaders.BRIGHT, external = true)))
    private val bright2d = Program(GlUtil.program(Shaders.VERTEX, Shaders.variant(Shaders.BRIGHT, external = false)))
    private val finalOes = Program(GlUtil.program(Shaders.VERTEX, Shaders.variant(Shaders.FINAL, external = true)))
    private val final2d = Program(GlUtil.program(Shaders.VERTEX, Shaders.variant(Shaders.FINAL, external = false)))
    private val blur = Program(GlUtil.program(Shaders.VERTEX, Shaders.BLUR))
    private val extraPrograms = HashMap<String, Program?>() // by look id; null = failed to compile, skipped

    private var bloomW = 0
    private var bloomH = 0
    private val bloomTex = IntArray(2)
    private val bloomFbo = IntArray(2)
    private var extraW = 0
    private var extraH = 0
    private var extraTex = 0
    private var extraFbo = 0

    private val identity = TexMatrix.rotation(0)

    /**
     * Renders [input] (OES when [external]) through [filter] into [targetFbo] (0 = the current EGL surface) at
     * outW×outH. [texMatrix] maps output to input coordinates; inW/inH is the input size (for the sharpen radius).
     */
    fun render(
        input: Int, external: Boolean, texMatrix: FloatArray, inW: Int, inH: Int,
        targetFbo: Int, outW: Int, outH: Int,
        filter: Filter, strength: Float, seed: Float, leakSeed: Long,
    ) {
        val s = filter.stock
        ensureBloom(outW, outH)

        // 1. Bright pass into bloom[0], in output orientation.
        val bright = if (external) brightOes else bright2d
        use(bright, bloomFbo[0], bloomW, bloomH)
        bindInput(input, external, 0, bright.loc("uTex"))
        GLES30.glUniformMatrix4fv(bright.loc("uTexMatrix"), 1, false, texMatrix, 0)
        GLES30.glUniform1f(bright.loc("uExposure"), s.exposure)
        GLES30.glUniform1f(bright.loc("uThreshold"), s.bloomThreshold.coerceIn(0f, 0.99f))
        draw()

        // 2. Two H+V blur iterations with growing spacing: a glow that is a fixed fraction of the frame.
        for (spacing in floatArrayOf(1f, 2f)) {
            blurPass(bloomTex[0], bloomFbo[1], spacing / bloomW, 0f)
            blurPass(bloomTex[1], bloomFbo[0], 0f, spacing / bloomH)
        }

        // 3. Final, into the target or into the ping-pong texture when the look has an extra pass.
        val extra = filter.extraPass?.let { extraProgram(s.id, it) }
        val finalTarget = if (extra != null) ensureExtra(outW, outH) else targetFbo
        val fin = if (external) finalOes else final2d
        use(fin, finalTarget, outW, outH)
        bindInput(input, external, 0, fin.loc("uTex"))
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bloomTex[0])
        GLES30.glUniform1i(fin.loc("uBloom"), 1)
        GLES30.glUniformMatrix4fv(fin.loc("uTexMatrix"), 1, false, texMatrix, 0)
        setLook(fin, s, inW, inH, outW, outH, strength, seed, leakSeed)
        draw()

        // 4. The look's own effect, if any.
        if (extra != null) {
            use(extra, targetFbo, outW, outH)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, extraTex)
            GLES30.glUniform1i(extra.loc("uTex"), 0)
            GLES30.glUniformMatrix4fv(extra.loc("uTexMatrix"), 1, false, identity, 0)
            GLES30.glUniform2f(extra.loc("uRes"), outW.toFloat(), outH.toFloat())
            GLES30.glUniform1f(extra.loc("uStrength"), strength)
            GLES30.glUniform1f(extra.loc("uSeed"), seed)
            draw()
        }
    }

    private fun setLook(p: Program, s: FilmStock, inW: Int, inH: Int, outW: Int, outH: Int, strength: Float, seed: Float, leakSeed: Long) {
        val short = minOf(outW, outH).toFloat()
        // Sharpen neighbour ≈ shortSide/1500 px of the input (docs/03), at least one texel.
        val reach = max(1f, minOf(inW, inH) / 1500f)
        GLES30.glUniform2f(p.loc("uRes"), outW.toFloat(), outH.toFloat())
        GLES30.glUniform2f(p.loc("uTexel"), reach / inW, reach / inH)
        GLES30.glUniform1f(p.loc("uStrength"), strength)
        GLES30.glUniform1f(p.loc("uSeed"), seed)
        GLES30.glUniform1f(p.loc("uExposure"), s.exposure)
        GLES30.glUniform1f(p.loc("uTemp"), s.temperature)
        GLES30.glUniform1f(p.loc("uTint"), s.tint)
        GLES30.glUniformMatrix3fv(p.loc("uMix"), 1, false, transpose3(s.channelMix), 0)
        GLES30.glUniform1f(p.loc("uRolloff"), s.highlightRolloff)
        GLES30.glUniform1f(p.loc("uBloomAmt"), s.bloom)
        GLES30.glUniform1f(p.loc("uHalation"), s.halation)
        GLES30.glUniform3fv(p.loc("uHalColor"), 1, s.halationColor, 0)
        GLES30.glUniform1f(p.loc("uContrast"), s.contrast)
        GLES30.glUniform1f(p.loc("uFade"), s.fade)
        GLES30.glUniform1f(p.loc("uSat"), s.saturation)
        GLES30.glUniform3fv(p.loc("uShadowTint"), 1, s.shadowTint, 0)
        GLES30.glUniform3fv(p.loc("uHighTint"), 1, s.highlightTint, 0)
        GLES30.glUniform1f(p.loc("uMono"), if (s.mono) 1f else 0f)
        GLES30.glUniform1f(p.loc("uSoftness"), s.softness)
        GLES30.glUniform3fv(p.loc("uSlope"), 1, s.slope, 0)
        GLES30.glUniform3fv(p.loc("uOffset"), 1, s.offset, 0)
        GLES30.glUniform3fv(p.loc("uPower"), 1, s.power, 0)
        GLES30.glUniform1fv(p.loc("uHue"), 6, s.hueShift, 0)
        GLES30.glUniform1fv(p.loc("uHueSat"), 6, s.hueSat, 0)
        GLES30.glUniform1f(p.loc("uHslOn"), if (s.hueShift.any { it != 0f } || s.hueSat.any { it != 0f }) 1f else 0f)
        GLES30.glUniform1f(p.loc("uJpeg"), s.jpeg)
        // 8x8 blocks of a ~1200 px-short-side (2 MP) sensor, scaled to this output: same look on preview and capture.
        GLES30.glUniform1f(p.loc("uBlockPx"), 8f * max(1f, short / 1200f))
        GLES30.glUniform1f(p.loc("uGrainColor"), s.grainColor)
        GLES30.glUniform1f(p.loc("uHotspot"), s.hotspot)
        GLES30.glUniform1f(p.loc("uDistortion"), s.distortion)
        GLES30.glUniform1f(p.loc("uSmear"), s.smear)
        GLES30.glUniform1f(p.loc("uSharpen"), s.sharpen)
        GLES30.glUniform1f(p.loc("uAberration"), s.aberration)
        GLES30.glUniform1f(p.loc("uVignette"), s.vignette)
        GLES30.glUniform1f(p.loc("uGrain"), s.grain)
        GLES30.glUniform1f(p.loc("uGrainPx"), max(1f, s.grainSize * short / 1080f))
        GLES30.glUniform1f(p.loc("uChroma"), s.chromaNoise)
        GLES30.glUniform1f(p.loc("uLeak"), s.lightLeak)
        GLES30.glUniform1f(p.loc("uDust"), s.dust)
        val leak = leakPosition(leakSeed)
        GLES30.glUniform2f(p.loc("uLeakPos"), leak.first, leak.second)
    }

    private fun blurPass(src: Int, dstFbo: Int, dx: Float, dy: Float) {
        use(blur, dstFbo, bloomW, bloomH)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, src)
        GLES30.glUniform1i(blur.loc("uTex"), 0)
        GLES30.glUniformMatrix4fv(blur.loc("uTexMatrix"), 1, false, identity, 0)
        GLES30.glUniform2f(blur.loc("uDir"), dx, dy)
        draw()
    }

    private fun use(p: Program, fbo: Int, w: Int, h: Int) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glViewport(0, 0, w, h)
        GLES30.glUseProgram(p.id)
    }

    private fun bindInput(input: Int, external: Boolean, unit: Int, location: Int) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit)
        GLES30.glBindTexture(if (external) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES30.GL_TEXTURE_2D, input)
        GLES30.glUniform1i(location, unit)
    }

    private fun draw() {
        val q = GlUtil.QUAD
        q.position(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, q)
        GLES30.glEnableVertexAttribArray(0)
        q.position(2)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, q)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
    }

    /** Bloom buffers: long side 448 px, output aspect. Same relative glow on preview and capture. */
    private fun ensureBloom(outW: Int, outH: Int) {
        val scale = BLOOM_LONG_SIDE / max(outW, outH).toFloat()
        val w = max(1, (outW * scale).roundToInt())
        val h = max(1, (outH * scale).roundToInt())
        if (w == bloomW && h == bloomH) return
        releaseBloom()
        for (i in 0..1) {
            bloomTex[i] = GlUtil.texture2D(w, h)
            bloomFbo[i] = GlUtil.framebuffer(bloomTex[i])
        }
        bloomW = w
        bloomH = h
    }

    private fun ensureExtra(w: Int, h: Int): Int {
        if (w != extraW || h != extraH) {
            releaseExtra()
            extraTex = GlUtil.texture2D(w, h)
            extraFbo = GlUtil.framebuffer(extraTex)
            extraW = w
            extraH = h
        }
        return extraFbo
    }

    private fun extraProgram(id: String, source: String): Program? = extraPrograms.getOrPut(id) {
        // A broken third-party shader must not take the camera down: log it and render the shared look alone.
        runCatching { Program(GlUtil.program(Shaders.VERTEX, source)) }
            .onFailure { android.util.Log.e("FilmPipeline", "Extra pass of '$id' failed to build", it) }
            .getOrNull()
    }

    private fun releaseBloom() {
        if (bloomW == 0) return
        bloomFbo.forEach(GlUtil::deleteFramebuffer)
        bloomTex.forEach(GlUtil::deleteTexture)
        bloomW = 0
        bloomH = 0
    }

    private fun releaseExtra() {
        if (extraW == 0) return
        GlUtil.deleteFramebuffer(extraFbo)
        GlUtil.deleteTexture(extraTex)
        extraW = 0
        extraH = 0
    }

    fun release() {
        releaseBloom()
        releaseExtra()
        (listOf(brightOes, bright2d, finalOes, final2d, blur) + extraPrograms.values.filterNotNull())
            .forEach { GLES30.glDeleteProgram(it.id) }
    }

    companion object {
        private const val BLOOM_LONG_SIDE = 448f

        /** Row-major 3x3 (as FilmStock stores it) to the column-major order GLSL expects. */
        fun transpose3(m: FloatArray) = floatArrayOf(m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8])

        /** A random point on the frame edge for the light leak, stable for a given seed. */
        fun leakPosition(seed: Long): Pair<Float, Float> {
            val r = Random(seed)
            val along = r.nextFloat()
            return when (r.nextInt(4)) {
                0 -> along to 0f
                1 -> along to 1f
                2 -> 0f to along
                else -> 1f to along
            }
        }
    }
}
