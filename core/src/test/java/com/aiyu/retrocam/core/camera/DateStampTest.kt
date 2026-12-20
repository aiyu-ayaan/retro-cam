package com.aiyu.retrocam.core.camera

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DateStampTest {
    @Test fun padsAndUsesTwoDigitYear() = assertEquals("'03 07 09", DateStamp.format(LocalDate.of(2003, 7, 9)))
    @Test fun centuryRollover() = assertEquals("'00 12 31", DateStamp.format(LocalDate.of(2000, 12, 31)))
    @Test fun currentDecade() = assertEquals("'26 12 20", DateStamp.format(LocalDate.of(2026, 12, 20)))
}
