package com.aiyu.retrocam.core.gl

/**
 * Texture-coordinate maths (docs/05 "Coordinate maths"). Matrices are column-major 4x4, ready for `glUniformMatrix4fv`,
 * and map an output position (u, v) to the input coordinate the shader samples.
 */
object TexMatrix {
    /**
     * Rotation by [degrees] (0/90/180/270, the JPEG's rotationDegrees) with an optional mirror applied first.
     * For a capture, (u, v) is "visual, y-down" on both sides: GL's bottom-up texture upload and glReadPixels cancel.
     */
    fun rotation(degrees: Int, mirror: Boolean = false): FloatArray {
        // u' = a·u + b·v + c ; v' = d·u + e·v + f
        var (a, b, c) = Triple(1f, 0f, 0f)
        var (d, e, f) = Triple(0f, 1f, 0f)
        when (((degrees % 360) + 360) % 360) {
            0 -> {}
            90 -> { a = 0f; b = 1f; c = 0f; d = -1f; e = 0f; f = 1f }
            180 -> { a = -1f; b = 0f; c = 1f; d = 0f; e = -1f; f = 1f }
            270 -> { a = 0f; b = -1f; c = 1f; d = 1f; e = 0f; f = 0f }
            else -> throw IllegalArgumentException("rotation must be a multiple of 90, was $degrees")
        }
        if (mirror) { c += a; a = -a; f += d; d = -d } // substitute u -> 1 - u
        return floatArrayOf(
            a, d, 0f, 0f,
            b, e, 0f, 0f,
            0f, 0f, 1f, 0f,
            c, f, 0f, 1f,
        )
    }

    /** Applies [m] to (u, v); the same maths the vertex shader runs. */
    fun apply(m: FloatArray, u: Float, v: Float): Pair<Float, Float> =
        (m[0] * u + m[4] * v + m[12]) to (m[1] * u + m[5] * v + m[13])

    /** Output size after rotating a w×h input. */
    fun rotatedSize(w: Int, h: Int, degrees: Int): Pair<Int, Int> = if (degrees % 180 == 0) w to h else h to w

    /** Smallest power-of-two sample size that brings the long side within [max] (BitmapFactory.inSampleSize). */
    fun sampleSizeFor(w: Int, h: Int, max: Int): Int {
        var s = 1
        while (maxOf(w, h) / s > max) s *= 2
        return s
    }
}
