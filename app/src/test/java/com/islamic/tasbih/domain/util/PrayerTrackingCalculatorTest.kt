package com.islamic.tasbih.domain.util

import com.islamic.tasbih.data.local.entity.CachedPrayerTime
import com.islamic.tasbih.data.local.entity.PrayerLogEntity
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTrackingStatus
import com.islamic.tasbih.domain.model.TrackingPeriodType
import com.islamic.tasbih.notification.PrayerAlarmScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PrayerTrackingCalculatorTest {

    @Test
    fun `weekRange aligns Saturday to Friday and respects negative week offsets`() {
        val sunday = LocalDate.of(2026, 12, 20) // Sunday
        val (start0, end0) = PrayerTrackingCalculator.weekRange(sunday, 0)
        assertEquals(DayOfWeek.SATURDAY, start0.dayOfWeek)
        assertEquals(DayOfWeek.FRIDAY, end0.dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 19), start0)
        assertEquals(LocalDate.of(2026, 12, 25), end0)

        val (startPrev, endPrev) = PrayerTrackingCalculator.weekRange(sunday, -1)
        assertEquals(LocalDate.of(2026, 12, 12), startPrev)
        assertEquals(LocalDate.of(2026, 12, 18), endPrev)
    }

    @Test
    fun `weekly and monthly summaries aggregate 5 main prayers and exclude future days from denominator`() {
        val today = LocalDate.of(2026, 12, 20) // Sun; current week Sat Dec 19..Fri Dec 25 -> 2 elapsed days
        val (wStart, wEnd) = PrayerTrackingCalculator.weekRange(today, 0)
        val logs = listOf(
            PrayerLogEntity("2026-12-19", PrayerName.FAJR.key, PrayerTrackingStatus.PRAYED_ON_TIME.key, 1L),
            PrayerLogEntity("2026-12-19", PrayerName.DHUHR.key, PrayerTrackingStatus.PRAYED_ON_TIME.key, 1L),
            PrayerLogEntity("2026-12-19", PrayerName.ASR.key, PrayerTrackingStatus.PRAYED_ON_TIME.key, 1L),
            PrayerLogEntity("2026-12-19", PrayerName.MAGHRIB.key, PrayerTrackingStatus.PRAYED_ON_TIME.key, 1L),
            PrayerLogEntity("2026-12-19", PrayerName.ISHA.key, PrayerTrackingStatus.PRAYED_ON_TIME.key, 1L),
            PrayerLogEntity("2026-12-20", PrayerName.FAJR.key, PrayerTrackingStatus.PRAYED_LATE.key, 2L),
            PrayerLogEntity("2026-12-20", PrayerName.DHUHR.key, PrayerTrackingStatus.MISSED.key, 2L)
        )

        val summary = PrayerTrackingCalculator.buildPeriodSummary(
            periodType = TrackingPeriodType.WEEKLY,
            startDate = wStart,
            endDate = wEnd,
            today = today,
            logsInRange = logs,
            allLogsUpToToday = logs
        )

        assertEquals(2, summary.elapsedDaysCount)
        assertEquals(10, summary.totalSlots) // 2 elapsed days * 5 prayers
        assertEquals(6, summary.completedCount) // 5 on time + 1 late
        assertEquals(5, summary.onTimeCount)
        assertEquals(1, summary.lateCount)
        assertEquals(1, summary.missedCount)
        assertEquals(60, summary.completionPercent)
        assertEquals(1, summary.fullDaysCount)
        assertEquals(1, summary.currentStreakDays) // Yesterday 2026-12-19 was 5/5

        val fajrStat = summary.perPrayerStats.first { it.prayer == PrayerName.FAJR }
        assertEquals(2, fajrStat.completedCount)
        assertEquals(100, fajrStat.completionPercent)

        val (mStart, mEnd) = PrayerTrackingCalculator.monthRange(today, 0)
        val monthSummary = PrayerTrackingCalculator.buildPeriodSummary(
            periodType = TrackingPeriodType.MONTHLY,
            startDate = mStart,
            endDate = mEnd,
            today = today,
            logsInRange = logs,
            allLogsUpToToday = logs
        )
        assertEquals(20, monthSummary.elapsedDaysCount)
        assertEquals(100, monthSummary.totalSlots) // 20 * 5 = 100
        assertEquals(6, monthSummary.completedCount)
    }

    @Test
    fun `tracking reminder schedules exactly 30 minutes after each prayer time`() {
        val today = CachedPrayerTime(
            slotKey = "today",
            dateKey = "20-12-2026",
            fajr = "05:10",
            sunrise = "06:35",
            dhuhr = "12:00",
            asr = "15:00",
            maghrib = "17:20",
            isha = "18:50",
            methodId = 4,
            methodName = "Umm al-Qura",
            locationLabel = "Makkah",
            hijriDay = 10,
            hijriMonthNumber = 7,
            hijriMonthAr = "رجب",
            hijriMonthEn = "Rajab",
            hijriYear = 1448,
            fetchedAtMillis = 0L
        )
        // At 12:15 (after Dhuhr 12:00, before 12:30 reminder): Dhuhr tracking reminder fires today at 12:30!
        val now = LocalDateTime.of(2026, 12, 20, 12, 15)
        val dhuhrResolved = PrayerAlarmScheduler.resolveNextTrackingReminderDateTime(
            prayer = PrayerName.DHUHR,
            todayCache = today,
            tomorrowCache = null,
            now = now
        )
        assertNotNull(dhuhrResolved)
        assertEquals(LocalDate.of(2026, 12, 20), dhuhrResolved!!.first)
        assertEquals(LocalTime.of(12, 30), dhuhrResolved.second.toLocalTime())

        // Fajr 05:10 + 30m = 05:40 already passed -> schedules tomorrow at 05:40 for tomorrow's date
        val fajrResolved = PrayerAlarmScheduler.resolveNextTrackingReminderDateTime(
            prayer = PrayerName.FAJR,
            todayCache = today,
            tomorrowCache = null,
            now = now
        )
        assertNotNull(fajrResolved)
        assertEquals(LocalDate.of(2026, 12, 21), fajrResolved!!.first)
        assertEquals(LocalTime.of(5, 40), fajrResolved.second.toLocalTime())
    }
}
