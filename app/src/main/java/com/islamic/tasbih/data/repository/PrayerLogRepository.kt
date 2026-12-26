package com.islamic.tasbih.data.repository

import com.islamic.tasbih.data.local.PrayerLogDao
import com.islamic.tasbih.data.local.entity.PrayerLogEntity
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTrackingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerLogRepository @Inject constructor(
    private val prayerLogDao: PrayerLogDao
) {
    fun observeDayStatuses(date: LocalDate): Flow<Map<PrayerName, PrayerTrackingStatus>> {
        return prayerLogDao.observeForDate(date.toString()).map { entries ->
            val raw = entries.associate { it.prayerKey to PrayerTrackingStatus.fromKey(it.status) }
            PrayerName.obligatoryPrayers.associateWith { prayer ->
                raw[prayer.key] ?: PrayerTrackingStatus.NOT_LOGGED
            }
        }
    }

    fun observeRange(startDate: LocalDate, endDate: LocalDate): Flow<List<PrayerLogEntity>> =
        prayerLogDao.observeRange(startDate.toString(), endDate.toString())

    fun observeUpTo(endDate: LocalDate): Flow<List<PrayerLogEntity>> =
        prayerLogDao.observeUpTo(endDate.toString())

    suspend fun getStatus(dateIso: String, prayer: PrayerName): PrayerTrackingStatus {
        if (!prayer.isObligatoryPrayer) return PrayerTrackingStatus.NOT_LOGGED
        val entry = prayerLogDao.getForDateAndPrayer(dateIso, prayer.key) ?: return PrayerTrackingStatus.NOT_LOGGED
        return PrayerTrackingStatus.fromKey(entry.status)
    }

    suspend fun isPrayerLogged(dateIso: String, prayer: PrayerName): Boolean =
        getStatus(dateIso, prayer) != PrayerTrackingStatus.NOT_LOGGED

    suspend fun setPrayerStatus(
        date: LocalDate,
        prayer: PrayerName,
        status: PrayerTrackingStatus
    ) {
        setPrayerStatus(date.toString(), prayer, status)
    }

    suspend fun setPrayerStatus(
        dateIso: String,
        prayer: PrayerName,
        status: PrayerTrackingStatus
    ) {
        if (!prayer.isObligatoryPrayer) return
        if (status == PrayerTrackingStatus.NOT_LOGGED) {
            prayerLogDao.delete(dateIso, prayer.key)
        } else {
            prayerLogDao.upsert(
                PrayerLogEntity(
                    dateIso = dateIso,
                    prayerKey = prayer.key,
                    status = status.key,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}
