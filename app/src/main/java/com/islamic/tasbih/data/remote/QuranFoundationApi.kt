package com.islamic.tasbih.data.remote

import com.islamic.tasbih.data.remote.dto.QuranChaptersResponse
import com.islamic.tasbih.data.remote.dto.QuranUthmaniVersesResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Online cross-verification client backed by Quran.com Foundation's KFGQPC Madinah Mushaf v4 API.
 * Used to verify integrity against the online Madinah Mushaf authority reference while all
 * reading works instantaneously offline from the SHA-256 verified KFGQPC v18 bundle.
 */
interface QuranFoundationApi {
    @GET("api/v4/chapters")
    suspend fun getChapters(
        @Query("language") language: String = "ar"
    ): QuranChaptersResponse

    @GET("api/v4/quran/verses/uthmani")
    suspend fun getUthmaniVersesByChapter(
        @Query("chapter_number") chapterNumber: Int
    ): QuranUthmaniVersesResponse
}
