package com.islamic.tasbih.data.local.entity

import androidx.room.Entity

/**
 * User bookmark in the Quran (المصحف الشريف) keyed by Surah + Ayah number.
 */
@Entity(
    tableName = "quran_bookmarks",
    primaryKeys = ["surahNumber", "ayahNumber"]
)
data class QuranBookmarkEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val surahNameAr: String,
    val createdAtMillis: Long
)
