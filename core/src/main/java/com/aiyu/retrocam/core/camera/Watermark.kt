package com.aiyu.retrocam.core.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the watermark says: the RetroCam mark always, then the date and a short line of the user's own. */
data class WatermarkSpec(val date: Boolean = false, val text: String = "") {
    companion object {
        const val MAX_TEXT = 24
    }
}

/**
 * Draws the watermark. On an instant print it sits on the bottom border in dark ink, like writing on the film;
 * on a bare photo it is small white type with a soft shadow in the bottom-left corner.
 */
object Watermark {
    private const val BRAND = "RetroCam"
    private val DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
    private const val INK = 0xFF3B352E.toInt()

    /** [print] came from [PhotoShape.frame]: the picture's width and the bottom border follow from its size. */
    fun onPrint(print: Bitmap, spec: WatermarkSpec, date: LocalDate = LocalDate.now()) {
        val picture = print.width / (1f + 2f * InstantFrame.SIDE)
        val border = picture * InstantFrame.BOTTOM
        val side = picture * InstantFrame.SIDE
        val top = print.height - border
        val size = border * 0.17f
        val canvas = Canvas(print)
        val y = top + border * 0.55f
        drawBrand(canvas, side * 1.2f, y, size, INK, shadow = false)
        val right = print.width - side * 1.2f
        val lines = lines(spec, date)
        val paint = text(size * 0.9f, INK, bold = false, shadow = false).apply { textAlign = Paint.Align.RIGHT }
        lines.reversed().forEachIndexed { i, line -> canvas.drawText(line, right, y - i * size * 1.25f, paint) }
    }

    fun onPhoto(photo: Bitmap, spec: WatermarkSpec, date: LocalDate = LocalDate.now()) {
        val short = minOf(photo.width, photo.height)
        val size = short * 0.032f
        val margin = short * 0.04f
        val canvas = Canvas(photo)
        val y = photo.height - margin
        drawBrand(canvas, margin, y, size, Color.WHITE, shadow = true)
        val paint = text(size * 0.85f, Color.WHITE, bold = false, shadow = true)
        lines(spec, date).reversed().forEachIndexed { i, line -> canvas.drawText(line, margin, y - (i + 1) * size * 1.35f, paint) }
    }

    private fun lines(spec: WatermarkSpec, date: LocalDate) = buildList {
        spec.text.trim().take(WatermarkSpec.MAX_TEXT).takeIf { it.isNotEmpty() }?.let(::add)
        if (spec.date) add(date.format(DATE))
    }

    /** The mark: a lens ring with a dot, then the name. Baseline at [y]. */
    private fun drawBrand(canvas: Canvas, x: Float, y: Float, size: Float, color: Int, shadow: Boolean) {
        val r = size * 0.42f
        val cx = x + r
        val cy = y - size * 0.36f
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = size * 0.11f
            if (shadow) setShadowLayer(size * 0.25f, 0f, 0f, 0x99000000.toInt())
        }
        canvas.drawCircle(cx, cy, r, ring)
        canvas.drawCircle(cx, cy, r * 0.35f, Paint(ring).apply { style = Paint.Style.FILL })
        canvas.drawText(BRAND, cx + r + size * 0.35f, y, text(size, color, bold = true, shadow = shadow))
    }

    private fun text(size: Float, color: Int, bold: Boolean, shadow: Boolean) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        letterSpacing = if (bold) 0.02f else 0f
        if (shadow) setShadowLayer(size * 0.25f, 0f, size * 0.05f, 0x99000000.toInt())
    }

}

/** Everything done to a photo after the film pass, in order. Shared by capture and the print preview screen. */
object Finish {
    fun apply(
        upright: Bitmap, aspect: Aspect, dateStamp: Boolean, frame: Boolean, watermark: WatermarkSpec?,
    ): Bitmap {
        // A landscape shot keeps its orientation: 3:4 becomes 4:3, 9:16 becomes 16:9.
        val ratio = if (upright.width > upright.height) 1f / aspect.ratio else aspect.ratio
        var photo = PhotoShape.crop(upright, ratio)
        if (dateStamp) DateStamp.draw(photo) // on the picture, inside any frame
        if (frame) {
            photo = PhotoShape.frame(photo)
            watermark?.let { Watermark.onPrint(photo, it) }
        } else {
            watermark?.let { Watermark.onPhoto(photo, it) }
        }
        return photo
    }
}
