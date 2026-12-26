package com.islamic.tasbih.domain.util

import com.islamic.tasbih.domain.model.NextPrayerCountdown
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTimeItem
import com.islamic.tasbih.notification.PrayerNotificationChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class QuranWirdCalculatorTest {

    private fun resolveAssetFile(): File {
        val candidates = listOf(
            File("app/src/main/assets/quran/kfgqpc_hafs_v18.json"),
            File("src/main/assets/quran/kfgqpc_hafs_v18.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate kfgqpc_hafs_v18.json")
    }

    @Test
    fun `buildDailyWirdSlice slices requested verses and wraps cleanly at end of Mushaf`() {
        val catalog = resolveAssetFile().inputStream().use { QuranDataParser.parseJsonStream(it) }

        val firstTen = QuranWirdCalculator.buildDailyWirdSlice(
            catalog = catalog,
            cursorAyahId = 1,
            ayahCount = 10
        )
        assertNotNull(firstTen)
        assertEquals(10, firstTen!!.ayahs.size)
        assertEquals(1, firstTen.startAyah.id)
        assertEquals(10, firstTen.endAyah.id)
        assertEquals(11, firstTen.nextCursorAyahId)

        // Tail slice near ayah 6236 wraps back to 1
        val tailSlice = QuranWirdCalculator.buildDailyWirdSlice(
            catalog = catalog,
            cursorAyahId = 6232,
            ayahCount = 10
        )
        assertNotNull(tailSlice)
        assertEquals(5, tailSlice!!.ayahs.size)
        assertEquals(6236, tailSlice.endAyah.id)
        assertEquals(1, tailSlice.nextCursorAyahId)
        assertEquals(100, tailSlice.completionPercent)
    }

    @Test
    fun `computeNextWirdTriggerDateTime picks today when future and tomorrow when passed`() {
        val now = LocalDateTime.of(LocalDate.of(2026, 12, 25), LocalTime.of(10, 0))
        val laterToday = QuranWirdCalculator.computeNextWirdTriggerDateTime(20, 30, now)
        assertEquals(LocalDate.of(2026, 12, 25), laterToday.toLocalDate())

        val tomorrowMorning = QuranWirdCalculator.computeNextWirdTriggerDateTime(8, 0, now)
        assertEquals(LocalDate.of(2026, 12, 26), tomorrowMorning.toLocalDate())
    }

    @Test
    fun `computePrayerIntervalProgress and celestial phases align with daily prayer schedule`() {
        val items = listOf(
            PrayerTimeItem(PrayerName.FAJR, "05:00", LocalTime.of(5, 0), isNext = false, isAlertEnabled = true),
            PrayerTimeItem(PrayerName.SUNRISE, "06:20", LocalTime.of(6, 20), isNext = false, isAlertEnabled = false),
            PrayerTimeItem(PrayerName.DHUHR, "12:00", LocalTime.of(12, 0), isNext = false, isAlertEnabled = true),
            PrayerTimeItem(PrayerName.ASR, "15:00", LocalTime.of(15, 0), isNext = true, isAlertEnabled = true),
            PrayerTimeItem(PrayerName.MAGHRIB, "17:30", LocalTime.of(17, 30), isNext = false, isAlertEnabled = true),
            PrayerTimeItem(PrayerName.ISHA, "19:00", LocalTime.of(19, 0), isNext = false, isAlertEnabled = true)
        )
        val nextAsr = NextPrayerCountdown(
            prayer = PrayerName.ASR,
            targetTimeFormatted = "15:00",
            remainingHours = 1,
            remainingMinutes = 30,
            isTomorrow = false
        )
        val midAfternoon = LocalDateTime.of(LocalDate.of(2026, 12, 25), LocalTime.of(13, 30))
        val progress = QuranWirdCalculator.computePrayerIntervalProgress(items, nextAsr, midAfternoon)
        assertEquals(50, progress)

        assertEquals(CelestialPhase.DAWN, QuranWirdCalculator.resolveCelestialPhase(items, LocalTime.of(5, 30)))
        assertEquals(CelestialPhase.MORNING, QuranWirdCalculator.resolveCelestialPhase(items, LocalTime.of(10, 0)))
        assertEquals(CelestialPhase.SUNSET, QuranWirdCalculator.resolveCelestialPhase(items, LocalTime.of(17, 45)))
        assertEquals(CelestialPhase.NIGHT, QuranWirdCalculator.resolveCelestialPhase(items, LocalTime.of(21, 0)))

        assertTrue(PrayerNotificationChannel.QURAN_WIRD_CHANNEL_ID.isNotBlank())
    }
}
