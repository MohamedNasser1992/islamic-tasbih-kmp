package com.islamic.tasbih.domain.util

import com.islamic.tasbih.data.local.entity.PrayerLogEntity
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTrackingStatus
import com.islamic.tasbih.domain.model.TrackingPeriodType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class PrayerBreakdownStat(
    val prayer: PrayerName,
    val onTimeCount: Int,
    val lateCount: Int,
    val missedCount: Int,
    val completedCount: Int,
    val targetDays: Int
) {
    val completionPercent: Int
        get() = if (targetDays <= 0) 0 else ((completedCount * 100f) / targetDays).roundToInt().coerceIn(0, 100)
}

data class DailyPrayerLogSummary(
    val date: LocalDate,
    val statuses: Map<PrayerName, PrayerTrackingStatus>,
    val isFuture: Boolean
) {
    val completedCount: Int
        get() = PrayerName.obligatoryPrayers.count { statuses[it]?.isCompleted == true }

    val onTimeCount: Int
        get() = PrayerName.obligatoryPrayers.count { statuses[it] == PrayerTrackingStatus.PRAYED_ON_TIME }
}

data class PrayerTrackingPeriodSummary(
    val periodType: TrackingPeriodType,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val elapsedDaysCount: Int,
    val totalSlots: Int,
    val completedCount: Int,
    val onTimeCount: Int,
    val lateCount: Int,
    val missedCount: Int,
    val fullDaysCount: Int,
    val currentStreakDays: Int,
    val perPrayerStats: List<PrayerBreakdownStat>,
    val dailyRows: List<DailyPrayerLogSummary>
) {
    val completionPercent: Int
        get() = if (totalSlots <= 0) 0 else ((completedCount * 100f) / totalSlots).roundToInt().coerceIn(0, 100)
}

object PrayerTrackingCalculator {

    /**
     * Computes week boundaries starting on Saturday (standard Islamic / Arabic week alignment).
     * [weekOffset] = 0 is the current week; -1 is last week, etc.
     */
    fun weekRange(today: LocalDate, weekOffset: Int): Pair<LocalDate, LocalDate> {
        val anchor = today.plusWeeks(weekOffset.toLong())
        val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
        val end = start.plusDays(6)
        return start to end
    }

    /**
     * Computes calendar month boundaries for [monthOffset] relative to [today].
     */
    fun monthRange(today: LocalDate, monthOffset: Int): Pair<LocalDate, LocalDate> {
        val ym = YearMonth.from(today).plusMonths(monthOffset.toLong())
        return ym.atDay(1) to ym.atEndOfMonth()
    }

    fun buildPeriodSummary(
        periodType: TrackingPeriodType,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate,
        logsInRange: List<PrayerLogEntity>,
        allLogsUpToToday: List<PrayerLogEntity>
    ): PrayerTrackingPeriodSummary {
        val logMap: Map<Pair<String, String>, PrayerTrackingStatus> = logsInRange.associate {
            (it.dateIso to it.prayerKey) to PrayerTrackingStatus.fromKey(it.status)
        }

        val dailyRows = mutableListOf<DailyPrayerLogSummary>()
        var cursor = startDate
        while (!cursor.isAfter(endDate)) {
            val iso = cursor.toString()
            val statusMap = PrayerName.obligatoryPrayers.associateWith { prayer ->
                logMap[iso to prayer.key] ?: PrayerTrackingStatus.NOT_LOGGED
            }
            dailyRows.add(
                DailyPrayerLogSummary(
                    date = cursor,
                    statuses = statusMap,
                    isFuture = cursor.isAfter(today)
                )
            )
            cursor = cursor.plusDays(1)
        }

        val elapsedRows = dailyRows.filter { !it.isFuture }
        val elapsedDays = elapsedRows.size
        val totalSlots = elapsedDays * PrayerName.obligatoryPrayers.size

        var onTimeTotal = 0
        var lateTotal = 0
        var missedTotal = 0
        var fullDays = 0

        for (day in elapsedRows) {
            if (day.completedCount == PrayerName.obligatoryPrayers.size) {
                fullDays++
            }
            for (prayer in PrayerName.obligatoryPrayers) {
                when (day.statuses[prayer]) {
                    PrayerTrackingStatus.PRAYED_ON_TIME -> onTimeTotal++
                    PrayerTrackingStatus.PRAYED_LATE -> lateTotal++
                    PrayerTrackingStatus.MISSED -> missedTotal++
                    else -> Unit
                }
            }
        }

        val perPrayerStats = PrayerName.obligatoryPrayers.map { prayer ->
            var pOnTime = 0
            var pLate = 0
            var pMissed = 0
            for (day in elapsedRows) {
                when (day.statuses[prayer]) {
                    PrayerTrackingStatus.PRAYED_ON_TIME -> pOnTime++
                    PrayerTrackingStatus.PRAYED_LATE -> pLate++
                    PrayerTrackingStatus.MISSED -> pMissed++
                    else -> Unit
                }
            }
            PrayerBreakdownStat(
                prayer = prayer,
                onTimeCount = pOnTime,
                lateCount = pLate,
                missedCount = pMissed,
                completedCount = pOnTime + pLate,
                targetDays = elapsedDays
            )
        }

        return PrayerTrackingPeriodSummary(
            periodType = periodType,
            startDate = startDate,
            endDate = endDate,
            elapsedDaysCount = elapsedDays,
            totalSlots = totalSlots,
            completedCount = onTimeTotal + lateTotal,
            onTimeCount = onTimeTotal,
            lateCount = lateTotal,
            missedCount = missedTotal,
            fullDaysCount = fullDays,
            currentStreakDays = computeStreakDays(today, allLogsUpToToday),
            perPrayerStats = perPrayerStats,
            dailyRows = dailyRows
        )
    }

    /**
     * Counts consecutive 5/5 completed days ending today (or ending yesterday if today is not yet complete).
     */
    fun computeStreakDays(today: LocalDate, allLogs: List<PrayerLogEntity>): Int {
        val completedByDate: Map<String, Set<String>> = allLogs
            .filter { PrayerTrackingStatus.fromKey(it.status).isCompleted }
            .groupBy { it.dateIso }
            .mapValues { (_, items) -> items.map { it.prayerKey }.toSet() }

        val requiredSize = PrayerName.obligatoryPrayers.size
        fun isDayComplete(date: LocalDate): Boolean =
            (completedByDate[date.toString()]?.size ?: 0) >= requiredSize

        var checkDate = if (isDayComplete(today)) today else today.minusDays(1)
        var streak = 0
        while (isDayComplete(checkDate)) {
            streak++
            checkDate = checkDate.minusDays(1)
            if (streak > 3650) break
        }
        return streak
    }
}
