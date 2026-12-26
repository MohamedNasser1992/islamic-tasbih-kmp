package com.islamic.tasbih.shared.domain.util

import com.islamic.tasbih.shared.domain.model.SharedDhikrReminder
import com.islamic.tasbih.shared.domain.model.SharedPrayerName
import com.islamic.tasbih.shared.domain.model.SharedPrayerTimes
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

data class SharedNextPrayer(
    val prayer: SharedPrayerName,
    val timeString: String,
    val remainingMinutes: Int
)

object SharedPrayerTimeCalculator {
    fun stripTimezone(raw: String): String =
        raw.substringBefore(" ").trim().take(5)

    fun parseMinutes(raw: String): Int? {
        val clean = stripTimezone(raw)
        val parts = clean.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun findNextPrayer(times: SharedPrayerTimes, nowMinutes: Int): SharedNextPrayer {
        val schedule = listOf(
            SharedPrayerName.FAJR to times.fajr,
            SharedPrayerName.DHUHR to times.dhuhr,
            SharedPrayerName.ASR to times.asr,
            SharedPrayerName.MAGHRIB to times.maghrib,
            SharedPrayerName.ISHA to times.isha
        )
        for ((prayer, raw) in schedule) {
            val mins = parseMinutes(raw) ?: continue
            if (mins > nowMinutes) {
                return SharedNextPrayer(prayer, stripTimezone(raw), mins - nowMinutes)
            }
        }
        val fajrMins = parseMinutes(times.fajr) ?: (5 * 60)
        return SharedNextPrayer(
            prayer = SharedPrayerName.FAJR,
            timeString = stripTimezone(times.fajr),
            remainingMinutes = (24 * 60 - nowMinutes) + fajrMins
        )
    }
}

object SharedDhikrReminderCalculator {
    val orderedDays: List<DayOfWeek> = listOf(
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY,
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY
    )

    fun dayBit(day: DayOfWeek): Int = 1 shl (day.ordinal)

    fun isDaySelected(mask: Int, day: DayOfWeek): Boolean = (mask and dayBit(day)) != 0

    fun toggleDay(mask: Int, day: DayOfWeek): Int = mask xor dayBit(day)

    fun dailyTriggerTimes(
        startHour: Int,
        startMinute: Int,
        repeatCountPerDay: Int,
        intervalMinutes: Int
    ): List<LocalTime> {
        val safeStart = startHour.coerceIn(0, 23) * 60 + startMinute.coerceIn(0, 59)
        val safeCount = repeatCountPerDay.coerceIn(1, 24)
        val safeInterval = intervalMinutes.coerceIn(15, 720)
        val out = mutableListOf<LocalTime>()
        for (i in 0 until safeCount) {
            val m = safeStart + i * safeInterval
            if (m >= 24 * 60) break
            out += LocalTime(m / 60, m % 60)
        }
        return out.distinct().sorted()
    }

    fun isEnabledAndScheduled(reminder: SharedDhikrReminder): Boolean =
        reminder.isEnabled && reminder.daysOfWeekMask != 0 && reminder.dhikrText.isNotBlank()
}
