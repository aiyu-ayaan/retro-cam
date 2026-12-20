package com.aiyu.retrocam.core.edit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import com.aiyu.retrocam.core.camera.DateStamp
import com.aiyu.retrocam.core.camera.PhotoSaver
import com.aiyu.retrocam.core.camera.PhotoShape
import com.aiyu.retrocam.core.gl.OffscreenProcessor
import com.aiyu.retrocam.filter.FilmStock
import com.aiyu.retrocam.filter.Filter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/** Crop shapes for the editor, width / height of the upright result. [ratio] null keeps the photo's own shape. */
enum class Crop(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null), SQUARE("1:1", 1f), FOUR_FIVE("4:5", 4f / 5f), THREE_FOUR("3:4", 3f / 4f),
    NINE_SIXTEEN("9:16", 9f / 16f), THREE_TWO("3:2", 3f / 2f), SIXTEEN_NINE("16:9", 16f / 9f),
}

/**
 * The editor's sliders. Signed ones run -1..1 with 0 neutral; the others 0..1. They map onto the same [FilmStock]
 * parameters the looks use, so an adjustment is just one more pass of the film shader.
 */
data class Adjust(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val fade: Float = 0f,
    val glow: Float = 0f,
    val sharpness: Float = 0f,
    val grain: Float = 0f,
    val vignette: Float = 0f,
    val leak: Float = 0f,
    val dust: Float = 0f,
) {
    val neutral: Boolean get() = this == Adjust()

    fun stock() = FilmStock(
        id = "adjust", name = "Adjust", tagline = "", swatch = 0L to 0L,
        exposure = exposure, temperature = warmth, tint = tint * 0.8f,
        contrast = contrast * 0.8f, saturation = 1f + saturation, fade = fade * 0.2f,
        highlightRolloff = if (glow > 0f) 0.8f else 0f, bloom = glow * 0.4f, bloomThreshold = 0.6f, halation = glow * 0.4f,
        sharpen = max(sharpness, 0f) * 1.2f, softness = max(-sharpness, 0f),
        grain = grain * 0.9f, grainSize = 1.4f, grainColor = 0.5f,
        vignette = vignette * 0.9f, lightLeak = leak, dust = dust,
    )
}

/** Everything the editor changes, applied in this order: flip, rotate, look, adjustments, crop, date stamp, frame. */
data class Edit(
    val look: Filter? = null,
    val strength: Float = 1f,
    val adjust: Adjust = Adjust(),
    val rotation: Int = 0, // clockwise, multiple of 90
    val flip: Boolean = false,
    val crop: Crop = Crop.ORIGINAL,
    val dateStamp: Boolean = false,
    val frame: Boolean = false,
)

/** Renders [Edit]s on the GPU (one [OffscreenProcessor]) for the live preview and the full-size save. Close when done. */
class PhotoEditor : AutoCloseable {
    private val processor = OffscreenProcessor()

    /** Decodes [uri] upright, long side at most [maxSide] and within the GPU limit, as a software bitmap GL can upload. */
    suspend fun load(context: Context, uri: Uri, maxSide: Int = Int.MAX_VALUE): Bitmap {
        val limit = minOf(maxSide, processor.maxSize())
        return withContext(Dispatchers.IO) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
                val long = max(info.size.width, info.size.height)
                if (long > limit) {
                    val s = limit.toFloat() / long
                    decoder.setTargetSize((info.size.width * s).roundToInt().coerceAtLeast(1), (info.size.height * s).roundToInt().coerceAtLeast(1))
                }
            }
        }
    }

    /** Applies [edit] to [source], which is recycled. The same [seed] gives the same grain, so previews hold still. */
    suspend fun render(source: Bitmap, edit: Edit, seed: Float = 7.3f, leakSeed: Long = 11L): Bitmap {
        var bmp = if (edit.flip) withContext(Dispatchers.Default) { mirrored(source) } else source
        val look = edit.look
        bmp = when {
            look != null -> processor.process(bmp, edit.rotation, look, edit.strength, seed, leakSeed)
            edit.rotation % 360 != 0 -> processor.process(bmp, edit.rotation, PLAIN, 1f, seed, leakSeed)
            else -> bmp
        }
        if (!edit.adjust.neutral) bmp = processor.process(bmp, 0, Filter(edit.adjust.stock()), 1f, seed + 1f, leakSeed)
        return withContext(Dispatchers.Default) {
            var out = edit.crop.ratio?.let { PhotoShape.crop(bmp, it) } ?: bmp
            if (!out.isMutable) out = out.copy(Bitmap.Config.ARGB_8888, true).also { out.recycle() }
            if (edit.dateStamp) DateStamp.draw(out)
            if (edit.frame) out = PhotoShape.frame(out)
            out
        }
    }

    /** Renders [edit] on the full-size [uri] and saves it as a new photo beside the original. Returns the new Uri. */
    suspend fun saveCopy(context: Context, uri: Uri, edit: Edit): Uri {
        val sourceJpeg = withContext(Dispatchers.IO) {
            checkNotNull(context.contentResolver.openInputStream(uri)) { "Cannot open $uri" }.use { it.readBytes() }
        }
        val full = load(context, uri)
        val out = render(full, edit, seed = kotlin.random.Random.nextFloat() * 64f, leakSeed = kotlin.random.Random.nextLong())
        return withContext(Dispatchers.IO) {
            try {
                PhotoSaver.save(context.applicationContext, out, sourceJpeg)
            } finally {
                out.recycle()
            }
        }
    }

    override fun close() = processor.close()

    private fun mirrored(src: Bitmap): Bitmap {
        val m = Matrix().apply { preScale(-1f, 1f) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true).also { if (it !== src) src.recycle() }
    }

    private companion object {
        /** Identity look: the film shader with every effect off, used to rotate on the GPU. */
        val PLAIN = Filter(FilmStock(id = "plain", name = "Original", tagline = "", swatch = 0L to 0L))
    }
}
