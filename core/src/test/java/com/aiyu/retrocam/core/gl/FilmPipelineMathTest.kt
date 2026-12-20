package com.aiyu.retrocam.core.gl

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class FilmPipelineMathTest {
    @Test fun transposeToColumnMajor() = assertArrayEquals(
        floatArrayOf(1f, 4f, 7f, 2f, 5f, 8f, 3f, 6f, 9f),
        FilmPipeline.transpose3(floatArrayOf(1f, 2f, 3f, 4f, 5f, 6f, 7f, 8f, 9f)),
        0f,
    )

    @Test fun leakSitsOnAnEdgeAndIsStable() {
        repeat(50) { seed ->
            val (x, y) = FilmPipeline.leakPosition(seed.toLong())
            assert(x == 0f || x == 1f || y == 0f || y == 1f) { "($x, $y) is not on an edge" }
            assertEquals(x to y, FilmPipeline.leakPosition(seed.toLong()))
        }
    }
}
