package com.islamic.tasbih.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HijriConverterTest {

    @Test
    fun `2026-11-14 converts to 4 Jumada al-Akhirah 1448 in Umm al-Qura`() {
        val info = HijriConverter.convert(LocalDate.of(2026, 11, 14), dayOffset = 0)
        assertEquals(4, info.day)
        assertEquals(6, info.monthNumber)
        assertEquals(1448, info.year)
        assertEquals("جُمَادَى الآخِرَة", info.monthNameAr)
        assertEquals(0, info.dayOffset)
    }

    @Test
    fun `positive and negative offsets shift day and clamp to -2 to +2`() {
        val date = LocalDate.of(2026, 11, 14)

        val plusOne = HijriConverter.convert(date, dayOffset = 1)
        assertEquals(5, plusOne.day)
        assertEquals(1, plusOne.dayOffset)

        val minusTwo = HijriConverter.convert(date, dayOffset = -2)
        assertEquals(2, minusTwo.day)
        assertEquals(-2, minusTwo.dayOffset)

        val clampedHigh = HijriConverter.convert(date, dayOffset = 10)
        assertEquals(2, clampedHigh.dayOffset)
        assertEquals(6, clampedHigh.day)

        val clampedLow = HijriConverter.convert(date, dayOffset = -9)
        assertEquals(-2, clampedLow.dayOffset)
        assertEquals(2, clampedLow.day)
    }

    @Test
    fun `negative offset across start of month rolls back to previous month`() {
        // 2026-11-11 is 1 Jumada al-Akhirah 1448
        val firstOfMonth = HijriConverter.convert(LocalDate.of(2026, 11, 11), dayOffset = 0)
        assertEquals(1, firstOfMonth.day)
        assertEquals(6, firstOfMonth.monthNumber)

        val prevDay = HijriConverter.convert(LocalDate.of(2026, 11, 11), dayOffset = -1)
        assertEquals(5, prevDay.monthNumber)
        assertEquals(30, prevDay.day)
    }
}

