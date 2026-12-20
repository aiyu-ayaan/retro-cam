package com.aiyu.retrocam.core.camera

/** A face on the upright preview, as fractions of its width and height (0..1). */
data class FaceBox(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Sensor face rectangles to the upright 3:4 preview. Pure maths so it is unit tested (docs/05 "Coordinate maths").
 * [fovLeft]..[fovBottom] is the sensor area the stream sees before the 4:3 crop: the active array on API 30+ with
 * zoom ratio (faces are then in post-zoom coordinates), else the crop region.
 */
object FaceMap {
    fun map(
        faceLeft: Int, faceTop: Int, faceRight: Int, faceBottom: Int,
        fovLeft: Int, fovTop: Int, fovRight: Int, fovBottom: Int,
        sensorOrientation: Int, front: Boolean,
    ): FaceBox {
        // The 4:3 stream is a centred crop of the field of view.
        var w = (fovRight - fovLeft).toFloat()
        var h = (fovBottom - fovTop).toFloat()
        var x0 = fovLeft.toFloat()
        var y0 = fovTop.toFloat()
        if (w / h > 4f / 3f) { val cw = h * 4f / 3f; x0 += (w - cw) / 2f; w = cw }
        else { val ch = w * 3f / 4f; y0 += (h - ch) / 2f; h = ch }
        val corners = listOf(
            rotate((faceLeft - x0) / w, (faceTop - y0) / h, sensorOrientation),
            rotate((faceRight - x0) / w, (faceBottom - y0) / h, sensorOrientation),
        ).map { (x, y) -> (if (front) 1f - x else x) to y } // the front preview is shown mirrored
        return FaceBox(
            corners.minOf { it.first }.coerceIn(0f, 1f), corners.minOf { it.second }.coerceIn(0f, 1f),
            corners.maxOf { it.first }.coerceIn(0f, 1f), corners.maxOf { it.second }.coerceIn(0f, 1f),
        )
    }

    /** Rotates a point (x right, y down) clockwise by the sensor orientation: sensor frame to upright frame. */
    private fun rotate(u: Float, v: Float, degrees: Int): Pair<Float, Float> = when ((degrees % 360 + 360) % 360) {
        90 -> (1f - v) to u
        180 -> (1f - u) to (1f - v)
        270 -> v to (1f - u)
        else -> u to v
    }
}
