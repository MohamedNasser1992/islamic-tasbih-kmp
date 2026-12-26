package com.islamic.tasbih.domain.util

import com.islamic.tasbih.domain.model.HijriDateInfo
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import kotlin.math.floor

/**
 * Converts Gregorian dates to Hijri (Umm al-Qura primary, Kuwaiti tabular algorithm fallback)
 * and applies user-configured manual day offset (-2..+2).
 *
 * Shifting the Gregorian date by [dayOffset] before Hijri conversion ensures month lengths
 * (29 vs 30 days) and Hijri year boundaries roll over naturally.
 */
object HijriConverter {

    val MONTH_NAMES_AR = listOf(
        "مُحَرَّم",
        "صَفَر",
        "رَبِيع الأَوَّل",
        "رَبِيع الثَّانِي",
        "جُمَادَى الأُولَى",
        "جُمَادَى الآخِرَة",
        "رَجَب",
        "شَعْبَان",
        "رَمَضَان",
        "شَوَّال",
        "ذُو الْقَعْدَة",
        "ذُو الْحِجَّة"
    )

    val MONTH_NAMES_EN = listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Ula",
        "Jumada al-Akhirah",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    fun clampOffset(offset: Int): Int = offset.coerceIn(-2, 2)

    fun convert(gregorianDate: LocalDate, dayOffset: Int = 0): HijriDateInfo {
        val safeOffset = clampOffset(dayOffset)
        val shiftedGregorian = gregorianDate.plusDays(safeOffset.toLong())

        val (day, month, year) = runCatching {
            val hijrah = HijrahChronology.INSTANCE.date(shiftedGregorian)
            Triple(
                hijrah.get(ChronoField.DAY_OF_MONTH),
                hijrah.get(ChronoField.MONTH_OF_YEAR),
                hijrah.get(ChronoField.YEAR_OF_ERA)
            )
        }.getOrElse {
            convertKuwaitiTabular(
                year = shiftedGregorian.year,
                month = shiftedGregorian.monthValue,
                day = shiftedGregorian.dayOfMonth
            )
        }

        val monthIdx = (month - 1).coerceIn(0, 11)
        return HijriDateInfo(
            day = day,
            monthNumber = month,
            monthNameAr = MONTH_NAMES_AR[monthIdx],
            monthNameEn = MONTH_NAMES_EN[monthIdx],
            year = year,
            gregorianDate = gregorianDate,
            dayOffset = safeOffset
        )
    }

    /**
     * Well-documented Kuwaiti/Tabular Islamic calendar algorithm (fallback when date is
     * outside JVM's Umm al-Qura lookup range or on restricted devices).
     */
    internal fun convertKuwaitiTabular(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        var m = month
        var y = year
        if (m < 3) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0).toInt()
        var b = 2 - a + floor(a / 4.0).toInt()
        if (y < 1583) b = 0
        if (y == 1582) {
            if (m > 10) b = -10
            if (m == 10) {
                b = 0
                if (day > 4) b = -10
            }
        }
        val jd = floor(365.25 * (y + 4716)).toInt() +
            floor(30.6001 * (m + 1)).toInt() + day + b - 1524

        val iYear = 10631.0 / 30.0
        val epochAstro = 1948084
        val shift1 = 8.01 / 60.0

        var z = jd - epochAstro
        val cyc = floor(z / 10631.0).toInt()
        z -= 10631 * cyc
        val j = floor((z - shift1) / iYear).toInt()
        val hijriYear = 30 * cyc + j
        z -= floor(j * iYear + shift1).toInt()
        var hijriMonth = floor((z + 28.5001) / 29.5).toInt()
        if (hijriMonth == 13) hijriMonth = 12
        val hijriDay = z - floor(29.5001 * hijriMonth - 29).toInt()

        return Triple(hijriDay.coerceIn(1, 30), hijriMonth.coerceIn(1, 12), hijriYear)
    }
}

