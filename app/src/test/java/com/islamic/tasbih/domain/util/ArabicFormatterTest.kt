package com.islamic.tasbih.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class ArabicFormatterTest {

    @Test
    fun `formatNumber renders Arabic-Indic numerals for ar locale`() {
        assertEquals("٣٣", ArabicFormatter.formatNumber(33, Locale("ar")))
        assertEquals("١٠٠", ArabicFormatter.formatNumber(100, Locale("ar")))
        assertEquals("33", ArabicFormatter.formatNumber(33, Locale.ENGLISH))
    }

    @Test
    fun `parseFlexibleInt handles both Arabic-Indic and Western digits`() {
        assertEquals(33, ArabicFormatter.parseFlexibleInt("٣٣"))
        assertEquals(120, ArabicFormatter.parseFlexibleInt("120"))
        assertEquals(99, ArabicFormatter.parseFlexibleInt(" ٩9 "))
    }
}

