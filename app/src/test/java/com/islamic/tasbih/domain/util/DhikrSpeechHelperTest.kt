package com.islamic.tasbih.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class DhikrSpeechHelperTest {

    @Test
    fun `arabic dhikr with tashkeel resolves to Arabic locale`() {
        val dhikr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ"
        assertTrue(DhikrSpeechHelper.containsArabicScript(dhikr))
        assertEquals("ar", DhikrSpeechHelper.resolveSpeechLocale(dhikr).language)
    }

    @Test
    fun `english custom dhikr resolves to English locale`() {
        val dhikr = "SubhanAllah wa bihamdihi"
        assertFalse(DhikrSpeechHelper.containsArabicScript(dhikr))
        assertEquals("en", DhikrSpeechHelper.resolveSpeechLocale(dhikr).language)
    }

    @Test
    fun `sanitize collapses extra whitespace and handles blank text`() {
        assertEquals(
            "الحمد لله رب العالمين",
            DhikrSpeechHelper.sanitizeForSpeech("  الحمد   لله\n\tرب العالمين  ")
        )
        assertEquals("", DhikrSpeechHelper.sanitizeForSpeech("   \n  "))
        assertEquals(
            "ar",
            DhikrSpeechHelper.resolveSpeechLocale("   ", Locale("ar")).language
        )
    }
}
