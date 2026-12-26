package com.islamic.tasbih.data.repository

import com.islamic.tasbih.data.local.PrayerTimeDao
import com.islamic.tasbih.data.local.entity.CachedPrayerTime
import com.islamic.tasbih.data.remote.AlAdhanApi
import com.islamic.tasbih.data.remote.dto.TimingsDataDto
import com.islamic.tasbih.domain.model.CalculationMethodOption
import com.islamic.tasbih.domain.model.LocationCoordinates
import com.islamic.tasbih.domain.util.PrayerTimeParser
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerTimeRepository @Inject constructor(
    private val prayerTimeDao: PrayerTimeDao,
    private val alAdhanApi: AlAdhanApi
) {
    companion object {
        const val SLOT_TODAY = "today"
        const val SLOT_TOMORROW = "tomorrow"
    }

    fun observeTodayCache(): Flow<CachedPrayerTime?> = prayerTimeDao.observeBySlot(SLOT_TODAY)

    fun observeTomorrowCache(): Flow<CachedPrayerTime?> = prayerTimeDao.observeBySlot(SLOT_TOMORROW)

    suspend fun getTodayCache(): CachedPrayerTime? = prayerTimeDao.getBySlot(SLOT_TODAY)

    suspend fun getTomorrowCache(): CachedPrayerTime? = prayerTimeDao.getBySlot(SLOT_TOMORROW)

    /**
     * Fetches today's and tomorrow's prayer times from AlAdhan API and caches them in Room.
     */
    suspend fun refreshPrayerTimes(
        coordinates: LocationCoordinates,
        method: CalculationMethodOption
    ): Result<CachedPrayerTime> {
        return runCatching {
            val today = LocalDate.now()
            val tomorrow = today.plusDays(1)
            val todayDateKey = today.format(PrayerTimeParser.apiDateFormatter)
            val tomorrowDateKey = tomorrow.format(PrayerTimeParser.apiDateFormatter)

            val todayResponse = fetchDay(coordinates, todayDateKey, method)
            val todayData = todayResponse.data
                ?: error("Empty prayer times data from AlAdhan")

            val todayEntity = mapDtoToEntity(
                slotKey = SLOT_TODAY,
                dateKey = todayDateKey,
                locationLabel = coordinates.label,
                requestedMethod = method,
                dto = todayData
            )
            prayerTimeDao.upsert(todayEntity)

            // Best-effort fetch for tomorrow so countdown & Fajr alarm rollover remain exact after Isha
            runCatching {
                val tomorrowResponse = fetchDay(coordinates, tomorrowDateKey, method)
                tomorrowResponse.data?.let { dto ->
                    prayerTimeDao.upsert(
                        mapDtoToEntity(
                            slotKey = SLOT_TOMORROW,
                            dateKey = tomorrowDateKey,
                            locationLabel = coordinates.label,
                            requestedMethod = method,
                            dto = dto
                        )
                    )
                }
            }

            todayEntity
        }
    }

    private suspend fun fetchDay(
        coordinates: LocationCoordinates,
        dateKey: String,
        method: CalculationMethodOption
    ) = if (coordinates.isManualCity &&
        !coordinates.cityQueryName.isNullOrBlank() &&
        !coordinates.countryQueryName.isNullOrBlank()
    ) {
        alAdhanApi.getTimingsByCity(
            date = dateKey,
            city = coordinates.cityQueryName,
            country = coordinates.countryQueryName,
            method = method.toApiQueryParam()
        )
    } else {
        alAdhanApi.getTimings(
            date = dateKey,
            latitude = coordinates.latitude,
            longitude = coordinates.longitude,
            method = method.toApiQueryParam()
        )
    }

    private fun mapDtoToEntity(
        slotKey: String,
        dateKey: String,
        locationLabel: String,
        requestedMethod: CalculationMethodOption,
        dto: TimingsDataDto
    ): CachedPrayerTime {
        val hijri = dto.date.hijri
        return CachedPrayerTime(
            slotKey = slotKey,
            dateKey = dateKey,
            fajr = PrayerTimeParser.stripTimezoneSuffix(dto.timings.fajr),
            sunrise = PrayerTimeParser.stripTimezoneSuffix(dto.timings.sunrise),
            dhuhr = PrayerTimeParser.stripTimezoneSuffix(dto.timings.dhuhr),
            asr = PrayerTimeParser.stripTimezoneSuffix(dto.timings.asr),
            maghrib = PrayerTimeParser.stripTimezoneSuffix(dto.timings.maghrib),
            isha = PrayerTimeParser.stripTimezoneSuffix(dto.timings.isha),
            methodId = dto.meta.method?.id ?: requestedMethod.apiId,
            methodName = dto.meta.method?.name.orEmpty(),
            locationLabel = locationLabel,
            hijriDay = hijri?.day?.toIntOrNull() ?: 1,
            hijriMonthNumber = hijri?.month?.number ?: 1,
            hijriMonthAr = hijri?.month?.ar.orEmpty(),
            hijriMonthEn = hijri?.month?.en.orEmpty(),
            hijriYear = hijri?.year?.toIntOrNull() ?: 1448,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }
}

