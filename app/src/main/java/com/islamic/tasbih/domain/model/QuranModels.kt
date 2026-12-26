package com.islamic.tasbih.domain.model

data class QuranAyah(
    val id: Int,
    val juz: Int,
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val page: Int,
    val lineStart: Int,
    val lineEnd: Int,
    val ayahNumber: Int,
    val uthmaniText: String,
    val imlaeiText: String
)

data class QuranSurahMeta(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val ayahCount: Int,
    val startPage: Int,
    val endPage: Int,
    val startJuz: Int,
    val isMeccan: Boolean
)

data class QuranJuzMeta(
    val number: Int,
    val startPage: Int,
    val endPage: Int,
    val startSurahNumber: Int,
    val startSurahNameAr: String,
    val startAyahNumber: Int
)

data class QuranSurahPageSection(
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val showSurahHeader: Boolean,
    val showBismillah: Boolean,
    val ayahs: List<QuranAyah>
)

data class QuranAuthorityMetadata(
    val authorityNameAr: String,
    val authorityNameEn: String,
    val editionLabelAr: String,
    val editionLabelEn: String,
    val authorityUrl: String,
    val expectedSha256: String,
    val actualSha256: String,
    val isIntegrityVerified: Boolean,
    val totalSurahs: Int,
    val totalPages: Int,
    val totalAyahs: Int
)

sealed class QuranOnlineVerificationResult {
    data object Idle : QuranOnlineVerificationResult()
    data object Checking : QuranOnlineVerificationResult()
    data class Verified(val chapterCount: Int, val firstVerseMatched: Boolean) : QuranOnlineVerificationResult()
    data class Failed(val reason: String?) : QuranOnlineVerificationResult()
}
