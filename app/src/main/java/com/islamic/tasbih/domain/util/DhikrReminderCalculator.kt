package com.islamic.tasbih.domain.util

import com.islamic.tasbih.data.local.entity.DhikrReminder
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Pure scheduling calculator for custom multi-alarm Adhkar & Tasbih reminders.
 *
 * - Supports 1..24 repeats per day starting at (startHour, startMinute) spaced by intervalMinutes.
 * - Supports arbitrary day-of-week selection via a 7-bit bitmask (Monday = bit 0 .. Sunday = bit 6).
 */
object DhikrReminderCalculator {

    const val MIN_REPEATS_PER_DAY = 1
    const val MAX_REPEATS_PER_DAY = 24
    val supportedRepeatPresets: List<Int> = listOf(1, 2, 3, 4, 6, 8, 12)
    val supportedIntervalMinutes: List<Int> = listOf(30, 60, 120, 180, 240)

    /** Display order starting on Saturday (standard Islamic / Arabic calendar week). */
    val orderedDaysOfWeek: List<DayOfWeek> = listOf(
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY,
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY
    )

    fun dayBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun isDaySelected(mask: Int, day: DayOfWeek): Boolean = (mask and dayBit(day)) != 0

    fun toggleDay(mask: Int, day: DayOfWeek): Int = mask xor dayBit(day)

    fun maskForDays(days: Collection<DayOfWeek>): Int {
        var mask = 0
        for (day in days) {
            mask = mask or dayBit(day)
        }
        return mask
    }

    /**
     * Returns all scheduled trigger times within a single calendar day (00:00..23:59).
     * Clamps/stops before midnight so repeats stay strictly on selected days.
     */
    fun dailyTriggerTimes(
        startHour: Int,
        startMinute: Int,
        repeatCountPerDay: Int,
        intervalMinutes: Int
    ): List<LocalTime> {
        val safeHour = startHour.coerceIn(0, 23)
        val safeMinute = startMinute.coerceIn(0, 59)
        val safeCount = repeatCountPerDay.coerceIn(MIN_REPEATS_PER_DAY, MAX_REPEATS_PER_DAY)
        val safeInterval = intervalMinutes.coerceIn(15, 720)

        val startTotal = safeHour * 60 + safeMinute
        val result = mutableListOf<LocalTime>()
        for (i in 0 until safeCount) {
            val minuteOfDay = startTotal + i * safeInterval
            if (minuteOfDay >= 24 * 60) break
            result += LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
        }
        return result.distinct().sorted()
    }

    /**
     * Resolves the next upcoming trigger LocalDateTime strictly after [now] + 5 seconds.
     */
    fun nextTriggerDateTime(
        reminder: DhikrReminder,
        now: LocalDateTime
    ): LocalDateTime? {
        if (!reminder.isEnabled || reminder.daysOfWeekMask == 0) return null
        val dailyTimes = dailyTriggerTimes(
            startHour = reminder.startHour,
            startMinute = reminder.startMinute,
            repeatCountPerDay = reminder.repeatCountPerDay,
            intervalMinutes = reminder.intervalMinutes
        )
        if (dailyTimes.isEmpty()) return null

        val threshold = now.plusSeconds(5)
        for (dayOffset in 0L..7L) {
            val date = now.toLocalDate().plusDays(dayOffset)
            if (!isDaySelected(reminder.daysOfWeekMask, date.dayOfWeek)) continue
            for (time in dailyTimes) {
                val candidate = LocalDateTime.of(date, time)
                if (candidate.isAfter(threshold)) {
                    return candidate
                }
            }
        }
        return null
    }

    /** Unique AlarmManager request code range (50_000..89_999), isolated from prayer/wird IDs. */
    fun alarmRequestCode(reminderId: Long): Int {
        val positive = (reminderId and 0x7FFFFFFFL) % 40_000L
        return 50_000 + positive.toInt()
    }

    /** Unique Notification ID range (60_000..99_999) so multiple reminders can coexist in shade. */
    fun notificationId(reminderId: Long): Int {
        val positive = (reminderId and 0x7FFFFFFFL) % 40_000L
        return 60_000 + positive.toInt()
    }
}
