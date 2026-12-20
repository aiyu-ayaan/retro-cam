package com.aiyu.retrocam

import com.aiyu.retrocam.filter.Filters
import org.junit.Assert.assertEquals
import org.junit.Test

class FiltersTest {
    @Test
    fun everyFilterModuleIsFoundInOrder() {
        assertEquals(
            listOf("ccd03", "gold200", "soft400", "tung800", "instant", "dispo", "expired", "mono400"),
            Filters.all.map { it.stock.id },
        )
    }
}
