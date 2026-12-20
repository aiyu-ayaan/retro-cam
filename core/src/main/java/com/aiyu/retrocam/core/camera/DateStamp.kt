package com.aiyu.retrocam.core.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import java.time.LocalDate

/** The orange `'YY MM DD` stamp of 90s and 2000s compacts, burned into the bottom right of a capture (docs/03). */
object DateStamp {
    const val COLOR = 0xFFFF8A1E.toInt()

    fun format(date: LocalDate): String = "'%02d %02d %02d".format(date.year % 100, date.monthValue, date.dayOfMonth)

    fun draw(bitmap: Bitmap, date: LocalDate = LocalDate.now()) {
        val short = minOf(bitmap.width, bitmap.height)
        // shortcut: bold monospace instead of a true 7-segment face; draw segments if the look needs it.
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = short * 0.035f / 0.72f // cap height ≈ 3.5 % of the short side
            textAlign = Paint.Align.RIGHT
            setShadowLayer(short * 0.006f, 0f, 0f, COLOR) // the slight glow of the LED stamp
        }
        val margin = short * 0.045f
        Canvas(bitmap).drawText(format(date), bitmap.width - margin, bitmap.height - margin, paint)
    }
}
