package com.aiyu.retrocam

import com.aiyu.retrocam.filter.Filters
import org.junit.Assert.assertEquals
import org.junit.Test

class FiltersTest {
    @Test
    fun everyFilterModuleIsFoundInOrder() {
        assertEquals(
            listOf(
                "tokyo96", "natsu", "ccd03", "flash", "vga", "gold200", "soft400", "tung800", "cine50", "slide64",
                "instant", "dispo", "showa", "expired", "xpro", "mono400", "sepia",
            ),
            Filters.all.map { it.stock.id },
        )
    }
}
