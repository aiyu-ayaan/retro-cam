package com.aiyu.retrocam.core.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoShapeTest {
    @Test
    fun cropsFourThreeToEachShape() {
        assertEquals(3000 to 4000, PhotoShape.cropSize(3000, 4000, 3f / 4f))
        assertEquals(3000 to 3000, PhotoShape.cropSize(3000, 4000, 1f))
        assertEquals(2250 to 4000, PhotoShape.cropSize(3000, 4000, 9f / 16f))
    }

    @Test
    fun printAspectMatchesTheBorders() {
        // A 1000x1000 picture gets 60 px sides and top and a 240 px bottom: 1120 x 1300.
        assertEquals(1120f / 1300f, InstantFrame.printAspect(1f), 1e-4f)
    }
}
