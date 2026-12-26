package com.islamic.tasbih.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuranDataParserTest {

    private fun resolveAssetFile(): File {
        val candidates = listOf(
            File("app/src/main/assets/quran/kfgqpc_hafs_v18.json"),
            File("src/main/assets/quran/kfgqpc_hafs_v18.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate kfgqpc_hafs_v18.json from ${File(".").absolutePath}")
    }

    @Test
    fun `bundled KFGQPC v18 dataset passes SHA-256 verification and parses complete Mushaf`() {
        val catalog = resolveAssetFile().inputStream().use { stream ->
            QuranDataParser.parseJsonStream(stream)
        }

        assertTrue("Expected KFGQPC SHA-256 match", catalog.authority.isIntegrityVerified)
        assertEquals(114, catalog.surahs.size)
        assertEquals(604, catalog.authority.totalPages)
        assertEquals(6236, catalog.ayahs.size)
        assertEquals(30, catalog.juzs.size)

        val fatihah = catalog.surahs.first()
        assertEquals(1, fatihah.number)
        assertEquals(7, fatihah.ayahCount)
        assertEquals(1, fatihah.startPage)
        assertTrue(fatihah.isMeccan)

        val baqarah = catalog.surahs[1]
        assertEquals(2, baqarah.number)
        assertEquals(286, baqarah.ayahCount)
        assertFalse(baqarah.isMeccan)
    }

    @Test
    fun `buildPageSections displays Bismillah on Al-Baqarah but suppresses on Al-Fatihah and At-Tawbah`() {
        val catalog = resolveAssetFile().inputStream().use { QuranDataParser.parseJsonStream(it) }

        val page1 = QuranDataParser.buildPageSections(catalog.byPage[1].orEmpty())
        assertEquals(1, page1.size)
        assertTrue(page1[0].showSurahHeader)
        assertFalse(page1[0].showBismillah) // Ayah 1 IS Bismillah in Al-Fatihah

        val page2 = QuranDataParser.buildPageSections(catalog.byPage[2].orEmpty())
        assertEquals(1, page2.size)
        assertTrue(page2[0].showSurahHeader)
        assertTrue(page2[0].showBismillah)

        val page187 = QuranDataParser.buildPageSections(catalog.byPage[187].orEmpty())
        val tawbah = page187.first { it.surahNumber == 9 }
        assertTrue(tawbah.showSurahHeader)
        assertFalse(tawbah.showBismillah) // Surah At-Tawbah has no opening Bismillah
    }

    @Test
    fun `normalizeArabicSearch strips diacritics and normalizes Alif variants`() {
        assertEquals("بسم الله الرحمن", QuranDataParser.normalizeArabicSearch("بِسْمِ اللَّهِ الرَّحْمَٰنِ"))
        assertEquals("اياك نعبد", QuranDataParser.normalizeArabicSearch("إِيَّاكَ نَعْبُدُ"))
        assertEquals("ا", QuranDataParser.normalizeArabicSearch("ٱ"))
    }
}
