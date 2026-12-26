package com.islamic.tasbih.ui.screens.prayer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.repository.LocationRepository
import com.islamic.tasbih.data.repository.PrayerLogRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.CalculationMethodOption
import com.islamic.tasbih.domain.model.FallbackCity
import com.islamic.tasbih.domain.model.HijriDateInfo
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTimesDay
import com.islamic.tasbih.domain.model.PrayerTrackingStatus
import com.islamic.tasbih.domain.model.TrackingPeriodType
import com.islamic.tasbih.domain.usecase.GetHijriDateUseCase
import com.islamic.tasbih.domain.usecase.GetPrayerTimesUseCase
import com.islamic.tasbih.domain.usecase.PrayerRefreshOutcome
import com.islamic.tasbih.domain.util.LocaleHelper
import com.islamic.tasbih.domain.util.PrayerTrackingCalculator
import com.islamic.tasbih.domain.util.PrayerTrackingPeriodSummary
import com.islamic.tasbih.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class LocationBannerState {
    NONE,
    PERMISSION_NEEDED,
    UNAVAILABLE
}

data class PrayerTimesUiState(
    val prayerTimes: PrayerTimesDay? = null,
    val hijriDate: HijriDateInfo? = null,
    val selectedMethod: CalculationMethodOption = CalculationMethodOption.AUTO,
    val selectedFallbackCityId: String? = null,
    val isLoading: Boolean = false,
    val hasNetworkWarning: Boolean = false,
    val locationBanner: LocationBannerState = LocationBannerState.NONE,
    val hasLocationPermission: Boolean = false,
    val hapticEnabled: Boolean = true,
    val accessibilityMode: Boolean = false,
    val trackingReminderEnabled: Boolean = true,
    val selectedLogDate: LocalDate = LocalDate.now(),
    val dayStatuses: Map<PrayerName, PrayerTrackingStatus> =
        PrayerName.obligatoryPrayers.associateWith { PrayerTrackingStatus.NOT_LOGGED },
    val periodType: TrackingPeriodType = TrackingPeriodType.WEEKLY,
    val periodOffset: Int = 0,
    val periodSummary: PrayerTrackingPeriodSummary? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PrayerTimesViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val getPrayerTimesUseCase: GetPrayerTimesUseCase,
    private val getHijriDateUseCase: GetHijriDateUseCase,
    private val settingsRepository: SettingsRepository,
    private val locationRepository: LocationRepository,
    private val prayerLogRepository: PrayerLogRepository,
    private val widgetUpdater: WidgetUpdater
) : ViewModel() {

    private val isLoading = MutableStateFlow(false)
    private val hasNetworkWarning = MutableStateFlow(false)
    private val locationBanner = MutableStateFlow(LocationBannerState.NONE)
    private val hasLocationPermission = MutableStateFlow(locationRepository.hasCoarseLocationPermission())

    private val selectedLogDate = MutableStateFlow(LocalDate.now())
    private val periodType = MutableStateFlow(TrackingPeriodType.WEEKLY)
    private val weekOffset = MutableStateFlow(0)
    private val monthOffset = MutableStateFlow(0)

    private val dayStatusesFlow = selectedLogDate.flatMapLatest { date ->
        prayerLogRepository.observeDayStatuses(date)
    }

    private val periodSummaryFlow = combine(
        periodType,
        weekOffset,
        monthOffset
    ) { type, wOff, mOff ->
        Triple(type, wOff, mOff)
    }.flatMapLatest { (type, wOff, mOff) ->
        val today = LocalDate.now()
        val (startDate, endDate) = when (type) {
            TrackingPeriodType.WEEKLY -> PrayerTrackingCalculator.weekRange(today, wOff)
            TrackingPeriodType.MONTHLY -> PrayerTrackingCalculator.monthRange(today, mOff)
        }
        combine(
            prayerLogRepository.observeRange(startDate, endDate),
            prayerLogRepository.observeUpTo(today)
        ) { inRange, upToToday ->
            PrayerTrackingCalculator.buildPeriodSummary(
                periodType = type,
                startDate = startDate,
                endDate = endDate,
                today = today,
                logsInRange = inRange,
                allLogsUpToToday = upToToday
            )
        }
    }

    private val trackingCombinedFlow = combine(
        selectedLogDate,
        dayStatusesFlow,
        periodType,
        weekOffset,
        monthOffset
    ) { date, statuses, pType, wOff, mOff ->
        TrackingUiSelection(
            selectedLogDate = date,
            dayStatuses = statuses,
            periodType = pType,
            periodOffset = if (pType == TrackingPeriodType.WEEKLY) wOff else mOff
        )
    }.combine(periodSummaryFlow) { sel, summary ->
        sel to summary
    }

    val uiState: StateFlow<PrayerTimesUiState> = combine(
        getPrayerTimesUseCase.observePrayerTimes(),
        getHijriDateUseCase.observeCurrentHijriDate(),
        settingsRepository.settingsFlow,
        combine(
            isLoading,
            hasNetworkWarning,
            locationBanner,
            hasLocationPermission
        ) { loading, netWarn, locBanner, permGranted ->
            StatusFlags(loading, netWarn, locBanner, permGranted)
        },
        trackingCombinedFlow
    ) { times, hijri, settings, flags, (trackingSel, summary) ->
        val (resContext, locale) = LocaleHelper.localizedContextAndLocale(
            appContext,
            settings.appLanguage
        )
        val localizedTimes = times?.copy(
            locationLabel = LocaleHelper.resolveLocationLabel(
                resContext = resContext,
                cachedLocationLabel = times.locationLabel,
                fallbackCityId = settings.fallbackCityId,
                locale = locale
            )
        )
        PrayerTimesUiState(
            prayerTimes = localizedTimes,
            hijriDate = hijri,
            selectedMethod = settings.calculationMethod,
            selectedFallbackCityId = settings.fallbackCityId,
            isLoading = flags.isLoading,
            hasNetworkWarning = flags.hasNetworkWarning || (times?.isFromCacheFallback == true),
            locationBanner = flags.locationBanner,
            hasLocationPermission = flags.hasLocationPermission,
            hapticEnabled = settings.hapticEnabled,
            accessibilityMode = settings.accessibilityMode,
            trackingReminderEnabled = settings.prayerTrackingReminderEnabled,
            selectedLogDate = trackingSel.selectedLogDate,
            dayStatuses = trackingSel.dayStatuses,
            periodType = trackingSel.periodType,
            periodOffset = trackingSel.periodOffset,
            periodSummary = summary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PrayerTimesUiState(
            hasLocationPermission = locationRepository.hasCoarseLocationPermission()
        )
    )

    private data class StatusFlags(
        val isLoading: Boolean,
        val hasNetworkWarning: Boolean,
        val locationBanner: LocationBannerState,
        val hasLocationPermission: Boolean
    )

    private data class TrackingUiSelection(
        val selectedLogDate: LocalDate,
        val dayStatuses: Map<PrayerName, PrayerTrackingStatus>,
        val periodType: TrackingPeriodType,
        val periodOffset: Int
    )

    init {
        refresh(force = false)
    }

    fun onPermissionResult(granted: Boolean) {
        hasLocationPermission.value = granted || locationRepository.hasCoarseLocationPermission()
        refresh(force = true)
    }

    fun refresh(force: Boolean = true) {
        viewModelScope.launch {
            hasLocationPermission.value = locationRepository.hasCoarseLocationPermission()
            isLoading.value = true
            when (getPrayerTimesUseCase.refresh(force = force)) {
                PrayerRefreshOutcome.Success -> {
                    hasNetworkWarning.value = false
                    locationBanner.value = LocationBannerState.NONE
                }
                PrayerRefreshOutcome.LocationPermissionDenied -> {
                    locationBanner.value = LocationBannerState.PERMISSION_NEEDED
                    hasNetworkWarning.value = false
                }
                PrayerRefreshOutcome.LocationUnavailable -> {
                    locationBanner.value = LocationBannerState.UNAVAILABLE
                    hasNetworkWarning.value = false
                }
                is PrayerRefreshOutcome.NetworkError -> {
                    hasNetworkWarning.value = true
                    locationBanner.value = LocationBannerState.NONE
                }
            }
            isLoading.value = false
        }
    }

    fun selectMethod(method: CalculationMethodOption) {
        viewModelScope.launch {
            settingsRepository.setCalculationMethod(method)
            refresh(force = true)
        }
    }

    fun selectFallbackCity(city: FallbackCity?) {
        viewModelScope.launch {
            settingsRepository.setFallbackCityId(city?.id)
            refresh(force = true)
        }
    }

    fun togglePrayerStatus(prayer: PrayerName, clickedStatus: PrayerTrackingStatus) {
        if (!prayer.isObligatoryPrayer) return
        val date = selectedLogDate.value
        if (date.isAfter(LocalDate.now())) return
        val current = uiState.value.dayStatuses[prayer] ?: PrayerTrackingStatus.NOT_LOGGED
        val next = if (current == clickedStatus) PrayerTrackingStatus.NOT_LOGGED else clickedStatus
        viewModelScope.launch {
            prayerLogRepository.setPrayerStatus(date, prayer, next)
            widgetUpdater.updatePrayer()
        }
    }

    fun setPrayerStatus(prayer: PrayerName, status: PrayerTrackingStatus) {
        if (!prayer.isObligatoryPrayer) return
        val date = selectedLogDate.value
        if (date.isAfter(LocalDate.now())) return
        viewModelScope.launch {
            prayerLogRepository.setPrayerStatus(date, prayer, status)
            widgetUpdater.updatePrayer()
        }
    }

    fun clearPrayerStatus(prayer: PrayerName) {
        setPrayerStatus(prayer, PrayerTrackingStatus.NOT_LOGGED)
    }

    fun shiftLogDate(daysDelta: Long) {
        val candidate = selectedLogDate.value.plusDays(daysDelta)
        val today = LocalDate.now()
        selectedLogDate.value = if (candidate.isAfter(today)) today else candidate
    }

    fun selectLogDate(date: LocalDate) {
        val today = LocalDate.now()
        selectedLogDate.value = if (date.isAfter(today)) today else date
    }

    fun selectPeriodType(type: TrackingPeriodType) {
        periodType.value = type
    }

    fun shiftPeriod(delta: Int) {
        when (periodType.value) {
            TrackingPeriodType.WEEKLY -> {
                weekOffset.value = (weekOffset.value + delta).coerceAtMost(0)
            }
            TrackingPeriodType.MONTHLY -> {
                monthOffset.value = (monthOffset.value + delta).coerceAtMost(0)
            }
        }
    }
}
