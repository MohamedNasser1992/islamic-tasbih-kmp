package com.islamic.tasbih.domain.usecase

import com.islamic.tasbih.data.repository.DeviceLocationResult
import com.islamic.tasbih.data.repository.LocationRepository
import com.islamic.tasbih.data.repository.PrayerTimeRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.LocationCoordinates
import com.islamic.tasbih.domain.model.PrayerTimesDay
import com.islamic.tasbih.domain.util.PrayerTimeParser
import com.islamic.tasbih.notification.PrayerAlarmScheduler
import com.islamic.tasbih.widget.WidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

sealed class PrayerRefreshOutcome {
    data object Success : PrayerRefreshOutcome()
    data object LocationPermissionDenied : PrayerRefreshOutcome()
    data object LocationUnavailable : PrayerRefreshOutcome()
    data class NetworkError(val message: String?) : PrayerRefreshOutcome()
}

@Singleton
class GetPrayerTimesUseCase @Inject constructor(
    private val prayerTimeRepository: PrayerTimeRepository,
    private val locationRepository: LocationRepository,
    private val settingsRepository: SettingsRepository,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val widgetUpdater: WidgetUpdater
) {
    private val minuteTicker: Flow<LocalDateTime> = flow {
        while (true) {
            val now = LocalDateTime.now()
            emit(now)
            val millisToNextMinute = ((60 - now.second) * 1000L - now.nano / 1_000_000L)
                .coerceIn(1_000L, 60_000L)
            delay(millisToNextMinute)
        }
    }

    fun observePrayerTimes(): Flow<PrayerTimesDay?> {
        return combine(
            prayerTimeRepository.observeTodayCache(),
            prayerTimeRepository.observeTomorrowCache(),
            settingsRepository.settingsFlow,
            minuteTicker
        ) { today, tomorrow, settings, now ->
            if (today == null) {
                null
            } else {
                val expectedTodayKey = LocalDate.now().format(PrayerTimeParser.apiDateFormatter)
                val staleDate = today.dateKey != expectedTodayKey
                PrayerTimeParser.buildPrayerTimesDay(
                    today = today,
                    tomorrow = tomorrow,
                    now = now,
                    enabledPrayers = settings.enabledPrayers,
                    isFromCacheFallback = staleDate
                )
            }
        }
    }

    suspend fun refresh(force: Boolean = false): PrayerRefreshOutcome {
        val settings = settingsRepository.getSnapshot()
        val cached = prayerTimeRepository.getTodayCache()
        val todayKey = LocalDate.now().format(PrayerTimeParser.apiDateFormatter)

        val needsFetch = force ||
            cached == null ||
            cached.dateKey != todayKey ||
            (settings.calculationMethod.apiId > 0 && cached.methodId != settings.calculationMethod.apiId)

        if (!needsFetch) {
            alarmScheduler.scheduleAllFromCache()
            widgetUpdater.updatePrayer()
            return PrayerRefreshOutcome.Success
        }

        val locationResult = locationRepository.resolveLocation()
        val coordinates: LocationCoordinates = when (locationResult) {
            is DeviceLocationResult.Available -> locationResult.coordinates
            DeviceLocationResult.PermissionDenied -> return PrayerRefreshOutcome.LocationPermissionDenied
            DeviceLocationResult.Unavailable -> return PrayerRefreshOutcome.LocationUnavailable
        }

        val apiResult = prayerTimeRepository.refreshPrayerTimes(
            coordinates = coordinates,
            method = settings.calculationMethod
        )
        return apiResult.fold(
            onSuccess = {
                alarmScheduler.scheduleAllFromCache()
                widgetUpdater.updatePrayer()
                PrayerRefreshOutcome.Success
            },
            onFailure = { error ->
                PrayerRefreshOutcome.NetworkError(error.localizedMessage)
            }
        )
    }
}

