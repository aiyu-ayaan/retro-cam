package com.aiyu.retrocam.core.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class FaceMapTest {
    private fun assertBox(expected: FaceBox, actual: FaceBox) {
        assertEquals(expected.left, actual.left, 1e-4f)
        assertEquals(expected.top, actual.top, 1e-4f)
        assertEquals(expected.right, actual.right, 1e-4f)
        assertEquals(expected.bottom, actual.bottom, 1e-4f)
    }

    @Test
    fun backCamera90TopLeftOfSensorIsTopRightOfUprightPreview() {
        // 4000x3000 sensor, face in the sensor's top-left quarter.
        val box = FaceMap.map(0, 0, 2000, 1500, 0, 0, 4000, 3000, 90, front = false)
        assertBox(FaceBox(0.5f, 0f, 1f, 0.5f), box)
    }

    @Test
    fun frontCamera270IsMirrored() {
        val box = FaceMap.map(0, 0, 2000, 1500, 0, 0, 4000, 3000, 270, front = true)
        // 270 puts the sensor's top-left at the bottom-left; the mirror moves it to the bottom-right.
        assertBox(FaceBox(0.5f, 0.5f, 1f, 1f), box)
    }

    @Test
    fun wideSensorIsCroppedToFourThree() {
        // 16:9 active array 1600x900: the 4:3 stream sees x 200..1400.
        val box = FaceMap.map(200, 0, 800, 450, 0, 0, 1600, 900, 0, front = false)
        assertBox(FaceBox(0f, 0f, 0.5f, 0.5f), box)
    }
}
