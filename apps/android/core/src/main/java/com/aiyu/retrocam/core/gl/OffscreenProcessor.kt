package com.aiyu.retrocam.core.gl

import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLUtils
import com.aiyu.retrocam.filter.Filter
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors

/**
 * Full-resolution film pass for captures: one thread "film-processor" that owns an EGL pbuffer context,
 * created on first use and reused. Captures queue on that thread.
 */
class OffscreenProcessor : AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor { Thread(it, "film-processor") }
    val dispatcher = executor.asCoroutineDispatcher()
    private var egl: EglCore? = null
    private var pipeline: FilmPipeline? = null
    private var limit = 0

    private fun ensureGl() {
        if (egl != null) return
        egl = EglCore().also { it.makeCurrent(it.pbuffer()) }
        pipeline = FilmPipeline()
        limit = GlUtil.maxRenderSize()
    }

    /** Largest side the GPU can render; decode captures within it. */
    suspend fun maxSize(): Int = withContext(dispatcher) { ensureGl(); limit }

    /**
     * Renders [source] through [filter], rotated upright by [rotationDegrees]. [source] is recycled once uploaded,
     * so only one full-size bitmap and the read-back buffer are alive at the peak.
     */
    suspend fun process(source: Bitmap, rotationDegrees: Int, filter: Filter, strength: Float, seed: Float, leakSeed: Long): Bitmap =
        withContext(dispatcher) {
            ensureGl()
            val inW = source.width
            val inH = source.height
            require(maxOf(inW, inH) <= limit) { "Input ${inW}x$inH exceeds the GL limit $limit" }
            val (outW, outH) = TexMatrix.rotatedSize(inW, inH, rotationDegrees)

            val input = GlUtil.texture2D(0, 0)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, source, 0)
            source.recycle()
            val output = GlUtil.texture2D(outW, outH)
            val fbo = GlUtil.framebuffer(output)
            try {
                pipeline!!.render(input, false, TexMatrix.rotation(rotationDegrees), inW, inH, fbo, outW, outH, filter, strength, seed, leakSeed)
                // shortcut: one direct buffer of the whole frame (200 MB at 50 MP, native heap); read in strips if that OOMs.
                val pixels = ByteBuffer.allocateDirect(outW * outH * 4).order(ByteOrder.nativeOrder())
                GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 1)
                GLES30.glReadPixels(0, 0, outW, outH, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pixels)
                GlUtil.check("glReadPixels")
                Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(pixels) }
            } finally {
                GlUtil.deleteFramebuffer(fbo)
                GlUtil.deleteTexture(output)
                GlUtil.deleteTexture(input)
            }
        }

    override fun close() {
        executor.execute {
            pipeline?.release()
            egl?.release()
        }
        executor.shutdown()
    }
}
