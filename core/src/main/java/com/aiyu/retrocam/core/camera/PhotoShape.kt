package com.aiyu.retrocam.core.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import kotlin.math.roundToInt

/** Picture shape and the optional instant-film border (docs/06). The sensor always captures 4:3; shapes are crops. */
enum class Aspect(val label: String, val ratio: Float) {
    THREE_FOUR("3:4", 3f / 4f), SQUARE("1:1", 1f), NINE_SIXTEEN("9:16", 9f / 16f);

    fun next() = entries[(ordinal + 1) % entries.size]
}

object InstantFrame {
    /** Border widths as fractions of the picture's width: even sides and top, a deep bottom to hold it by. */
    const val SIDE = 0.06f
    const val BOTTOM = 0.24f
    const val COLOR = 0xFFF4F0E6.toInt() // warm white of instant film

    /** Width / height of the whole print, picture plus border, for a picture of [aspect] (width / height). */
    fun printAspect(aspect: Float) = (1f + 2f * SIDE) / (1f / aspect + SIDE + BOTTOM)
}

object PhotoShape {
    /** Centred crop of an upright bitmap to [aspect] (width / height). Recycles the source when it crops. */
    fun crop(src: Bitmap, aspect: Float): Bitmap {
        val (w, h) = cropSize(src.width, src.height, aspect)
        if (w == src.width && h == src.height) return src
        // A fresh mutable bitmap: createBitmap(src, x, y, w, h) is immutable and the date stamp draws on it.
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val dx = (src.width - w) / 2
        val dy = (src.height - h) / 2
        Canvas(out).drawBitmap(src, Rect(dx, dy, dx + w, dy + h), Rect(0, 0, w, h), null)
        src.recycle()
        return out
    }

    fun cropSize(w: Int, h: Int, aspect: Float): Pair<Int, Int> =
        if (w.toFloat() / h > aspect) (h * aspect).roundToInt().coerceAtMost(w) to h
        else w to (w / aspect).roundToInt().coerceAtMost(h)

    /** The picture on an instant-film print. Recycles the source. */
    fun frame(src: Bitmap): Bitmap {
        val side = (src.width * InstantFrame.SIDE).roundToInt()
        val bottom = (src.width * InstantFrame.BOTTOM).roundToInt()
        val out = Bitmap.createBitmap(src.width + 2 * side, src.height + side + bottom, Bitmap.Config.ARGB_8888)
        Canvas(out).apply {
            drawColor(InstantFrame.COLOR)
            drawBitmap(src, side.toFloat(), side.toFloat(), null)
        }
        src.recycle()
        return out
    }
}
