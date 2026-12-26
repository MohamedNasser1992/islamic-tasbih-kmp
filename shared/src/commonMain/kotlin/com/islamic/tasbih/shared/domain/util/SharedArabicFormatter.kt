package com.islamic.tasbih.shared.domain.util

object SharedArabicFormatter {
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun isArabicTag(languageTag: String): Boolean =
        languageTag.lowercase().startsWith("ar")

    fun toArabicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(arabicDigits[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun formatNumber(value: Int, isArabic: Boolean): String =
        if (isArabic) toArabicDigits(value.toString()) else value.toString()

    fun formatTwoDigits(value: Int): String =
        if (value < 10) "0$value" else value.toString()

    fun formatTimeDisplay(rawTime: String, isArabic: Boolean): String {
        val clean = rawTime.substringBefore(" ").trim()
        return if (isArabic) toArabicDigits(clean) else clean
    }
}
