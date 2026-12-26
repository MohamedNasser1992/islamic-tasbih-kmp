package com.islamic.tasbih.shared.domain.util

import com.islamic.tasbih.shared.domain.model.SharedPrayerName
import com.islamic.tasbih.shared.domain.model.SharedPrayerTimes
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedCalculatorsTest {

    @Test
    fun `qibla bearing from Riyadh points west-southwest toward Makkah`() {
        val bearing = SharedQiblaCalculator.calculateQiblaBearing(24.7136, 46.6753)
        assertTrue(bearing in 240.0..250.0, "Expected Riyadh Qibla ~244°, got $bearing")
    }

    @Test
    fun `hijri converter applies manual offset and clamps range`() {
        val d = LocalDate(2026, 12, 26)
        val base = SharedHijriConverter.gregorianToHijri(d, 0)
        val plus = SharedHijriConverter.gregorianToHijri(d, 5) // clamped to +2
        assertEquals(2, plus.offsetDays)
        assertTrue(base.year >= 1447)
    }

    @Test
    fun `arabic formatter converts digits cleanly`() {
        assertEquals("١٢:٣٠", SharedArabicFormatter.formatTimeDisplay("12:30 (+03)", true))
        assertEquals("12:30", SharedArabicFormatter.formatTimeDisplay("12:30 (+03)", false))
    }

    @Test
    fun `next prayer calculator identifies upcoming prayer`() {
        val times = SharedPrayerTimes(
            dateKey = "26-12-2026",
            fajr = "05:10",
            sunrise = "06:30",
            dhuhr = "12:15",
            asr = "15:20",
            maghrib = "17:45",
            isha = "19:15",
            methodId = 4,
            locationLabel = "Makkah",
            lastUpdatedMillis = 1L
        )
        val next = SharedPrayerTimeCalculator.findNextPrayer(times, 13 * 60)
        assertEquals(SharedPrayerName.ASR, next.prayer)
        assertEquals(140, next.remainingMinutes)
    }

    @Test
    fun `dhikr reminder daily times stay within calendar day`() {
        val times = SharedDhikrReminderCalculator.dailyTriggerTimes(8, 0, 3, 120)
        assertEquals(listOf(LocalTime(8, 0), LocalTime(10, 0), LocalTime(12, 0)), times)
    }
}
