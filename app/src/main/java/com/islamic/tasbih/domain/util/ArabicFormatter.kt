package com.islamic.tasbih.domain.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object ArabicFormatter {
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun isArabicLocale(locale: Locale = Locale.getDefault()): Boolean =
        locale.language.equals("ar", ignoreCase = true)

    fun formatNumber(value: Int, locale: Locale = Locale.getDefault()): String {
        val raw = value.toString()
        return if (isArabicLocale(locale)) toArabicDigits(raw) else raw
    }

    fun formatNumber(value: Long, locale: Locale = Locale.getDefault()): String {
        val raw = value.toString()
        return if (isArabicLocale(locale)) toArabicDigits(raw) else raw
    }

    fun formatTimeDisplay(hhmm: String, locale: Locale = Locale.getDefault()): String {
        return if (isArabicLocale(locale)) toArabicDigits(hhmm) else hhmm
    }

    fun toArabicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(arabicDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseFlexibleInt(input: String): Int? {
        val normalized = StringBuilder(input.length)
        for (ch in input.trim()) {
            when (ch) {
                in '0'..'9' -> normalized.append(ch)
                in '٠'..'٩' -> normalized.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> normalized.append(('0'.code + (ch.code - '۰'.code)).toChar())
            }
        }
        return normalized.toString().toIntOrNull()
    }

    fun formatGregorianDate(date: LocalDate, locale: Locale = Locale.getDefault()): String {
        val effectiveLocale = if (isArabicLocale(locale)) Locale("ar", "SA") else Locale.ENGLISH
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(effectiveLocale)
        val formatted = date.format(formatter)
        return if (isArabicLocale(locale)) toArabicDigits(formatted) else formatted
    }

    fun formatTimestamp(millis: Long, locale: Locale = Locale.getDefault()): String {
        val effectiveLocale = if (isArabicLocale(locale)) Locale("ar", "SA") else Locale.ENGLISH
        val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(effectiveLocale)
        val formatted = zdt.format(formatter)
        return if (isArabicLocale(locale)) toArabicDigits(formatted) else formatted
    }
}

