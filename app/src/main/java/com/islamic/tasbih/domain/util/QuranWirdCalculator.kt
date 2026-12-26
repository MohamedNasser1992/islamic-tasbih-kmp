package com.islamic.tasbih.domain.util

import com.islamic.tasbih.domain.model.DailyQuranWirdSlice
import com.islamic.tasbih.domain.model.NextPrayerCountdown
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTimeItem
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

enum class CelestialPhase {
    DAWN,
    MORNING,
    AFTERNOON,
    SUNSET,
    NIGHT
}

/**
 * Pure domain calculations for Daily Quran Wird slices, scheduling triggers,
 * prayer-interval widget progress, and celestial phase icons.
 */
object QuranWirdCalculator {

    val supportedWirdCounts: List<Int> = listOf(5, 10, 15, 20)

    fun buildDailyWirdSlice(
        catalog: ParsedQuranCatalog,
        cursorAyahId: Int,
        ayahCount: Int
    ): DailyQuranWirdSlice? {
        val allAyahs = catalog.ayahs
        if (allAyahs.isEmpty()) return null

        val total = allAyahs.size
        val clampedCount = ayahCount.coerceIn(1, 50).coerceAtMost(total)
        val startIndex = allAyahs.indexOfFirst { it.id == cursorAyahId }
            .let { idx -> if (idx >= 0) idx else 0 }

        val endExclusive = (startIndex + clampedCount).coerceAtMost(total)
        val slice = allAyahs.subList(startIndex, endExclusive)
        if (slice.isEmpty()) return null

        val nextCursorIndex = if (endExclusive >= total) 0 else endExclusive
        val nextCursorId = allAyahs[nextCursorIndex].id
        val progressPercent = ((slice.last().id * 100f) / total).toInt().coerceIn(1, 100)

        return DailyQuranWirdSlice(
            startAyah = slice.first(),
            endAyah = slice.last(),
            ayahs = slice,
            nextCursorAyahId = nextCursorId,
            totalAyahsInMushaf = total,
            completionPercent = progressPercent
        )
    }

    fun buildVersePreviewText(
        slice: DailyQuranWirdSlice,
        maxLength: Int = 115
    ): String {
        val joined = slice.ayahs.take(2).joinToString(" ") { it.imlaeiText.trim() }.trim()
        if (joined.isEmpty()) return ""
        val clipped = if (joined.length > maxLength) {
            joined.take(maxLength).trimEnd() + "…"
        } else {
            joined
        }
        return "﴿$clipped﴾"
    }

    fun formatWirdRangeSummary(
        slice: DailyQuranWirdSlice,
        locale: Locale,
        isArabic: Boolean
    ): String {
        val startNum = ArabicFormatter.formatNumber(slice.startAyah.ayahNumber, locale)
        val endNum = ArabicFormatter.formatNumber(slice.endAyah.ayahNumber, locale)
        val startSurah = if (isArabic) slice.startAyah.surahNameAr else slice.startAyah.surahNameEn
        val endSurah = if (isArabic) slice.endAyah.surahNameAr else slice.endAyah.surahNameEn
        return if (slice.startAyah.surahNumber == slice.endAyah.surahNumber) {
            "$startSurah ($startNum–$endNum)"
        } else {
            "$startSurah $startNum – $endSurah $endNum"
        }
    }

    fun computeNextWirdTriggerDateTime(
        hour: Int,
        minute: Int,
        now: LocalDateTime
    ): LocalDateTime {
        val targetTime = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        val todayCandidate = LocalDateTime.of(now.toLocalDate(), targetTime)
        return if (todayCandidate.isAfter(now.plusSeconds(5))) {
            todayCandidate
        } else {
            todayCandidate.plusDays(1)
        }
    }

    /**
     * Computes progress percentage [0..100] from the preceding prayer to [next]
     * so the Dashboard widget gold progress bar fills smoothly across the current prayer window.
     */
    fun computePrayerIntervalProgress(
        items: List<PrayerTimeItem>,
        next: NextPrayerCountdown?,
        now: LocalDateTime
    ): Int {
        if (next == null) return 0
        val obligatory = items.filter { it.name.isObligatoryPrayer }
        if (obligatory.size < 2) return 0

        val todayDate = now.toLocalDate()
        val nextDate = if (next.isTomorrow) todayDate.plusDays(1) else todayDate
        val nextIdx = obligatory.indexOfFirst { it.name == next.prayer }
        if (nextIdx < 0) return 0

        val nextTime = obligatory[nextIdx].time
        val nextDateTime = LocalDateTime.of(nextDate, nextTime)

        val prevTime: LocalTime
        val prevDateTime: LocalDateTime
        if (nextIdx == 0) {
            prevTime = obligatory.last().time
            val prevDate = if (next.isTomorrow) todayDate else todayDate.minusDays(1)
            prevDateTime = LocalDateTime.of(prevDate, prevTime)
        } else {
            prevTime = obligatory[nextIdx - 1].time
            prevDateTime = LocalDateTime.of(todayDate, prevTime)
        }

        val totalSeconds = Duration.between(prevDateTime, nextDateTime).seconds.coerceAtLeast(1L)
        val elapsedSeconds = Duration.between(prevDateTime, now).seconds.coerceIn(0L, totalSeconds)
        return ((elapsedSeconds * 100L) / totalSeconds).toInt().coerceIn(2, 100)
    }

    fun resolveCelestialPhase(
        items: List<PrayerTimeItem>,
        now: LocalTime
    ): CelestialPhase {
        val fajr = items.firstOrNull { it.name == PrayerName.FAJR }?.time ?: LocalTime.of(5, 0)
        val sunrise = items.firstOrNull { it.name == PrayerName.SUNRISE }?.time ?: LocalTime.of(6, 15)
        val dhuhr = items.firstOrNull { it.name == PrayerName.DHUHR }?.time ?: LocalTime.of(12, 15)
        val asr = items.firstOrNull { it.name == PrayerName.ASR }?.time ?: LocalTime.of(15, 30)
        val maghrib = items.firstOrNull { it.name == PrayerName.MAGHRIB }?.time ?: LocalTime.of(18, 0)
        val isha = items.firstOrNull { it.name == PrayerName.ISHA }?.time ?: LocalTime.of(19, 20)

        return when {
            now.isBefore(fajr) -> CelestialPhase.NIGHT
            now.isBefore(sunrise) -> CelestialPhase.DAWN
            now.isBefore(dhuhr.plusMinutes(90)) -> CelestialPhase.MORNING
            now.isBefore(asr.plusMinutes(45)) -> CelestialPhase.AFTERNOON
            now.isBefore(isha) -> if (now.isBefore(maghrib)) CelestialPhase.AFTERNOON else CelestialPhase.SUNSET
            else -> CelestialPhase.NIGHT
        }
    }
}
