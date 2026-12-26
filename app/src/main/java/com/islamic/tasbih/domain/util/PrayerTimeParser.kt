package com.islamic.tasbih.domain.util

import com.islamic.tasbih.data.local.entity.CachedPrayerTime
import com.islamic.tasbih.domain.model.NextPrayerCountdown
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTimeItem
import com.islamic.tasbih.domain.model.PrayerTimesDay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object PrayerTimeParser {
    private val tzSuffixRegex = Regex("\\s*\\(.*\\)$")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    val apiDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US)

    /**
     * Strips timezone suffix like "05:12 (+03)" or "05:12 (EET)" -> "05:12".
     */
    fun stripTimezoneSuffix(raw: String): String {
        val cleaned = raw.replace(tzSuffixRegex, "").trim()
        return if (cleaned.length >= 5) cleaned.substring(0, 5) else cleaned
    }

    fun parseLocalTime(raw: String): LocalTime {
        val cleaned = stripTimezoneSuffix(raw)
        return runCatching { LocalTime.parse(cleaned, timeFormatter) }
            .getOrElse { LocalTime.MIDNIGHT }
    }

    fun buildPrayerTimesDay(
        today: CachedPrayerTime,
        tomorrow: CachedPrayerTime?,
        now: LocalDateTime,
        enabledPrayers: Map<PrayerName, Boolean>,
        isFromCacheFallback: Boolean
    ): PrayerTimesDay {
        val todayEntries = listOf(
            PrayerName.FAJR to parseLocalTime(today.fajr),
            PrayerName.SUNRISE to parseLocalTime(today.sunrise),
            PrayerName.DHUHR to parseLocalTime(today.dhuhr),
            PrayerName.ASR to parseLocalTime(today.asr),
            PrayerName.MAGHRIB to parseLocalTime(today.maghrib),
            PrayerName.ISHA to parseLocalTime(today.isha)
        )

        val todayDate = runCatching { LocalDate.parse(today.dateKey, apiDateFormatter) }
            .getOrElse { now.toLocalDate() }

        val obligatoryToday = todayEntries.filter { it.first.isObligatoryPrayer }
        val nextToday = obligatoryToday.firstOrNull { (_, time) ->
            LocalDateTime.of(todayDate, time).isAfter(now)
        }

        val (nextPrayerName, nextTargetDateTime, isTomorrow) = if (nextToday != null) {
            Triple(nextToday.first, LocalDateTime.of(todayDate, nextToday.second), false)
        } else {
            val tomorrowFajrTime = tomorrow?.let { parseLocalTime(it.fajr) }
                ?: obligatoryToday.first().second
            Triple(
                PrayerName.FAJR,
                LocalDateTime.of(todayDate.plusDays(1), tomorrowFajrTime),
                true
            )
        }

        val duration = Duration.between(now, nextTargetDateTime).coerceAtLeast(Duration.ZERO)
        val totalMinutes = (duration.seconds + 59) / 60 // ceil minute for intuitive countdown
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60

        val items = todayEntries.map { (name, time) ->
            PrayerTimeItem(
                name = name,
                formattedTime = time.format(timeFormatter),
                time = time,
                isNext = !isTomorrow && name == nextPrayerName,
                isAlertEnabled = if (name.isObligatoryPrayer) {
                    enabledPrayers[name] ?: true
                } else {
                    false
                }
            )
        }

        val countdown = NextPrayerCountdown(
            prayer = nextPrayerName,
            targetTimeFormatted = nextTargetDateTime.toLocalTime().format(timeFormatter),
            remainingHours = hours,
            remainingMinutes = minutes,
            isTomorrow = isTomorrow
        )

        return PrayerTimesDay(
            dateKey = today.dateKey,
            items = items,
            nextPrayer = countdown,
            methodId = today.methodId,
            methodName = today.methodName,
            locationLabel = today.locationLabel,
            fetchedAtMillis = today.fetchedAtMillis,
            isFromCacheFallback = isFromCacheFallback
        )
    }
}

