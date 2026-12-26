package com.islamic.tasbih.domain.util

import com.islamic.tasbih.data.local.entity.CachedPrayerTime
import com.islamic.tasbih.domain.model.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class PrayerTimeParserTest {

    private fun sampleCache(dateKey: String = "14-11-2026") = CachedPrayerTime(
        slotKey = "today",
        dateKey = dateKey,
        fajr = "05:12 (+03)",
        sunrise = "06:31 (+03)",
        dhuhr = "12:05 (EET)",
        asr = "15:17",
        maghrib = "17:39",
        isha = "19:09",
        methodId = 4,
        methodName = "Umm Al-Qura University, Makkah",
        locationLabel = "Makkah",
        hijriDay = 4,
        hijriMonthNumber = 6,
        hijriMonthAr = "جمادى الآخرة",
        hijriMonthEn = "Jumada al-Akhirah",
        hijriYear = 1448,
        fetchedAtMillis = 1_700_000_000_000L
    )

    @Test
    fun `stripTimezoneSuffix removes parenthesized zone names`() {
        assertEquals("05:12", PrayerTimeParser.stripTimezoneSuffix("05:12 (+03)"))
        assertEquals("12:05", PrayerTimeParser.stripTimezoneSuffix("12:05 (EET)"))
        assertEquals("19:09", PrayerTimeParser.stripTimezoneSuffix("19:09"))
    }

    @Test
    fun `next prayer midday selects Asr and computes countdown`() {
        val now = LocalDateTime.of(2026, 11, 14, 13, 47)
        val day = PrayerTimeParser.buildPrayerTimesDay(
            today = sampleCache(),
            tomorrow = null,
            now = now,
            enabledPrayers = PrayerName.obligatoryPrayers.associateWith { true },
            isFromCacheFallback = false
        )

        val next = day.nextPrayer
        assertNotNull(next)
        assertEquals(PrayerName.ASR, next!!.prayer)
        assertFalse(next.isTomorrow)
        assertEquals(1L, next.remainingHours)
        assertEquals(30L, next.remainingMinutes)
        assertTrue(day.items.first { it.name == PrayerName.ASR }.isNext)
    }

    @Test
    fun `after Isha rolls over to tomorrow Fajr`() {
        val tomorrow = sampleCache("15-11-2026").copy(slotKey = "tomorrow", fajr = "05:13")
        val now = LocalDateTime.of(2026, 11, 14, 21, 13)
        val day = PrayerTimeParser.buildPrayerTimesDay(
            today = sampleCache(),
            tomorrow = tomorrow,
            now = now,
            enabledPrayers = PrayerName.obligatoryPrayers.associateWith { true },
            isFromCacheFallback = false
        )

        val next = day.nextPrayer!!
        assertEquals(PrayerName.FAJR, next.prayer)
        assertTrue(next.isTomorrow)
        assertEquals("05:13", next.targetTimeFormatted)
        assertEquals(8L, next.remainingHours)
        assertEquals(0L, next.remainingMinutes)
    }
}

