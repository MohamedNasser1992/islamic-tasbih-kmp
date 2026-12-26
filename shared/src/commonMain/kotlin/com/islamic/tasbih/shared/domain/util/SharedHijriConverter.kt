package com.islamic.tasbih.shared.domain.util

import com.islamic.tasbih.shared.domain.model.SharedHijriDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * Pure Kotlin Multiplatform Kuwaiti / tabular Islamic Hijri calendar converter
 * using kotlinx-datetime (zero java.time dependencies).
 */
object SharedHijriConverter {
    private val arabicMonths = listOf(
        "مُحَرَّم", "صَفَر", "رَبِيع الأَوَّل", "رَبِيع الثَّانِي",
        "جُمَادَى الأُولَى", "جُمَادَى الآخِرَة", "رَجَب", "شَعْبَان",
        "رَمَضَان", "شَوَّال", "ذُو القَعْدَة", "ذُو الحِجَّة"
    )

    private val englishMonths = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun clampOffset(offset: Int): Int = offset.coerceIn(-2, 2)

    fun gregorianToHijri(date: LocalDate, dayOffset: Int = 0): SharedHijriDate {
        val clamped = clampOffset(dayOffset)
        val adjusted = date.plus(clamped, DateTimeUnit.DAY)
        val jd = gregorianToJulianDay(adjusted.year, adjusted.monthNumber, adjusted.dayOfMonth)
        val l0 = jd - 1948440 + 10632
        val n = (l0 - 1) / 10631
        val l1 = l0 - 10631 * n + 354
        val j = ((10985 - l1) / 5316) * ((50 * l1) / 17719) + (l1 / 5670) * ((43 * l1) / 15238)
        val l2 = l1 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = ((24 * l2) / 709).coerceIn(1, 12)
        val day = (l2 - (709 * month) / 24).coerceIn(1, 30)
        val year = 30 * n + j - 30

        return SharedHijriDate(
            day = day,
            monthNumber = month,
            monthNameAr = arabicMonths[month - 1],
            monthNameEn = englishMonths[month - 1],
            year = year,
            offsetDays = clamped
        )
    }

    private fun gregorianToJulianDay(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }
}
