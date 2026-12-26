package com.islamic.tasbih.data.remote.dto

import com.google.gson.annotations.SerializedName

data class QuranChaptersResponse(
    @SerializedName("chapters") val chapters: List<QuranChapterDto> = emptyList()
)

data class QuranChapterDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name_arabic") val nameArabic: String = "",
    @SerializedName("verses_count") val versesCount: Int = 0
)

data class QuranUthmaniVersesResponse(
    @SerializedName("verses") val verses: List<QuranUthmaniVerseDto> = emptyList()
)

data class QuranUthmaniVerseDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("verse_key") val verseKey: String = "",
    @SerializedName("text_uthmani") val textUthmani: String = ""
)
