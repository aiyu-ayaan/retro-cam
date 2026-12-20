package com.aiyu.retrocam.core.gl

import org.junit.Assert.assertEquals
import org.junit.Test

class TexMatrixTest {
    private fun check(deg: Int, mirror: Boolean, u: Float, v: Float, eu: Float, ev: Float) {
        val (ou, ov) = TexMatrix.apply(TexMatrix.rotation(deg, mirror), u, v)
        assertEquals("u for $deg/$mirror", eu, ou, 1e-6f)
        assertEquals("v for $deg/$mirror", ev, ov, 1e-6f)
    }

    // Table from docs/05: 0 -> (u, v), 90 -> (v, 1-u), 180 -> (1-u, 1-v), 270 -> (1-v, u). Point (0.2, 0.7).
    @Test fun identity() = check(0, false, 0.2f, 0.7f, 0.2f, 0.7f)
    @Test fun rot90() = check(90, false, 0.2f, 0.7f, 0.7f, 0.8f)
    @Test fun rot180() = check(180, false, 0.2f, 0.7f, 0.8f, 0.3f)
    @Test fun rot270() = check(270, false, 0.2f, 0.7f, 0.3f, 0.2f)

    // Mirror substitutes u -> 1 - u first: (0.2, 0.7) becomes (0.8, 0.7), then the rotation.
    @Test fun mirror0() = check(0, true, 0.2f, 0.7f, 0.8f, 0.7f)
    @Test fun mirror90() = check(90, true, 0.2f, 0.7f, 0.7f, 0.2f)
    @Test fun mirror180() = check(180, true, 0.2f, 0.7f, 0.2f, 0.3f)
    @Test fun mirror270() = check(270, true, 0.2f, 0.7f, 0.3f, 0.8f)

    @Test fun negativeAndFullTurnsNormalise() {
        assertEquals(TexMatrix.rotation(270).toList(), TexMatrix.rotation(-90).toList())
        assertEquals(TexMatrix.rotation(0).toList(), TexMatrix.rotation(360).toList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOddAngles() {
        TexMatrix.rotation(45)
    }

    @Test fun rotatedSizeSwapsOnQuarterTurns() {
        assertEquals(3000 to 4000, TexMatrix.rotatedSize(4000, 3000, 90))
        assertEquals(4000 to 3000, TexMatrix.rotatedSize(4000, 3000, 180))
    }

    @Test fun sampleSizeFitsTheGlLimit() {
        assertEquals(1, TexMatrix.sampleSizeFor(8160, 6120, 16384))
        assertEquals(2, TexMatrix.sampleSizeFor(16400, 12300, 16384))
        assertEquals(4, TexMatrix.sampleSizeFor(16400, 12300, 8192))
    }
}
