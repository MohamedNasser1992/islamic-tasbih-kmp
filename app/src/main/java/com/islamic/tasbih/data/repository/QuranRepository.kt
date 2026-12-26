package com.islamic.tasbih.data.repository

import android.content.Context
import com.islamic.tasbih.data.local.QuranBookmarkDao
import com.islamic.tasbih.data.local.entity.QuranBookmarkEntity
import com.islamic.tasbih.data.remote.QuranFoundationApi
import com.islamic.tasbih.domain.model.QuranAyah
import com.islamic.tasbih.domain.model.QuranOnlineVerificationResult
import com.islamic.tasbih.domain.model.QuranSurahMeta
import com.islamic.tasbih.domain.util.ParsedQuranCatalog
import com.islamic.tasbih.domain.util.QuranDataParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuranRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bookmarkDao: QuranBookmarkDao,
    private val quranFoundationApi: QuranFoundationApi
) {
    private val loadMutex = Mutex()
    @Volatile
    private var cachedCatalog: ParsedQuranCatalog? = null

    suspend fun getCatalog(): ParsedQuranCatalog {
        cachedCatalog?.let { return it }
        return loadMutex.withLock {
            cachedCatalog?.let { return@withLock it }
            val loaded = withContext(Dispatchers.IO) {
                context.assets.open("quran/kfgqpc_hafs_v18.json").use { stream ->
                    QuranDataParser.parseJsonStream(stream)
                }
            }
            cachedCatalog = loaded
            loaded
        }
    }

    suspend fun searchSurahs(query: String): List<QuranSurahMeta> {
        val catalog = getCatalog()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return catalog.surahs
        val norm = QuranDataParser.normalizeArabicSearch(trimmed)
        val numQuery = trimmed.toIntOrNull()
        return catalog.surahs.filter { surah ->
            (numQuery != null && (surah.number == numQuery || surah.startPage == numQuery)) ||
                QuranDataParser.normalizeArabicSearch(surah.nameAr).contains(norm) ||
                surah.nameEn.contains(trimmed, ignoreCase = true)
        }
    }

    suspend fun searchAyahs(query: String, limit: Int = 50): List<QuranAyah> {
        val catalog = getCatalog()
        val norm = QuranDataParser.normalizeArabicSearch(query)
        if (norm.length < 2) return emptyList()
        return catalog.ayahs
            .asSequence()
            .filter { ayah ->
                QuranDataParser.normalizeArabicSearch(ayah.imlaeiText).contains(norm)
            }
            .take(limit)
            .toList()
    }

    fun observeBookmarks(): Flow<List<QuranBookmarkEntity>> = bookmarkDao.observeAll()

    fun observeIsBookmarked(surahNumber: Int, ayahNumber: Int): Flow<Boolean> =
        bookmarkDao.observeIsBookmarked(surahNumber, ayahNumber)

    suspend fun addBookmark(ayah: QuranAyah) {
        bookmarkDao.upsert(
            QuranBookmarkEntity(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                pageNumber = ayah.page,
                surahNameAr = ayah.surahNameAr,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeBookmark(surahNumber: Int, ayahNumber: Int) {
        bookmarkDao.delete(surahNumber, ayahNumber)
    }

    suspend fun toggleBookmark(ayah: QuranAyah, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            removeBookmark(ayah.surahNumber, ayah.ayahNumber)
        } else {
            addBookmark(ayah)
        }
    }

    /**
     * Optional online cross-verification against Quran.com Foundation's KFGQPC v4 endpoint
     * confirming Surah count (114) and Al-Fatihah Basmalah parity with the bundled official release.
     */
    suspend fun verifyAgainstOnlineAuthority(): QuranOnlineVerificationResult {
        return runCatching {
            val catalog = getCatalog()
            val chaptersResp = quranFoundationApi.getChapters()
            val surah1Resp = quranFoundationApi.getUthmaniVersesByChapter(1)
            val remoteFirst = surah1Resp.verses.firstOrNull()?.textUthmani.orEmpty()
            val localFirst = catalog.bySurah[1]?.firstOrNull()?.imlaeiText.orEmpty()
            val normalizedRemote = QuranDataParser.normalizeArabicSearch(remoteFirst)
            val normalizedLocal = QuranDataParser.normalizeArabicSearch(localFirst)
            QuranOnlineVerificationResult.Verified(
                chapterCount = chaptersResp.chapters.size,
                firstVerseMatched = normalizedRemote.isNotEmpty() && normalizedRemote == normalizedLocal
            )
        }.getOrElse { error ->
            QuranOnlineVerificationResult.Failed(error.localizedMessage)
        }
    }
}
