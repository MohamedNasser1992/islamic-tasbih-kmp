package com.islamic.tasbih.domain.util

import com.islamic.tasbih.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LocaleHelperTest {

    @Test
    fun `resolveLocale maps explicit app languages accurately`() {
        val arLocale = LocaleHelper.resolveLocale(AppLanguage.ARABIC)
        val enLocale = LocaleHelper.resolveLocale(AppLanguage.ENGLISH)

        assertEquals("ar", arLocale.language)
        assertEquals("en", enLocale.language)
        assertTrue(ArabicFormatter.isArabicLocale(arLocale))
        assertFalse(ArabicFormatter.isArabicLocale(enLocale))
    }

    @Test
    fun `app language formats prayer and numeric outputs in chosen locale`() {
        val arLocale = LocaleHelper.resolveLocale(AppLanguage.ARABIC)
        val enLocale = LocaleHelper.resolveLocale(AppLanguage.ENGLISH)

        assertEquals("٠٥:١٢", ArabicFormatter.formatTimeDisplay("05:12", arLocale))
        assertEquals("05:12", ArabicFormatter.formatTimeDisplay("05:12", enLocale))
        assertEquals("١٠", ArabicFormatter.formatNumber(10, arLocale))
        assertEquals("10", ArabicFormatter.formatNumber(10, enLocale))
    }
}
