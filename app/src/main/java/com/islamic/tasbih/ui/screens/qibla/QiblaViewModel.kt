package com.islamic.tasbih.ui.screens.qibla

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.FallbackCity
import com.islamic.tasbih.domain.model.SensorAccuracyLevel
import com.islamic.tasbih.domain.usecase.CalculateQiblaUseCase
import com.islamic.tasbih.domain.usecase.QiblaLocationState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QiblaUiState(
    val locationState: QiblaLocationState? = null,
    val selectedFallbackCityId: String? = null,
    val deviceHeadingDegrees: Double = 0.0,
    val accuracyLevel: SensorAccuracyLevel = SensorAccuracyLevel.MEDIUM,
    val hasCompassSensor: Boolean = true,
    val isLoading: Boolean = false
)

@HiltViewModel
class QiblaViewModel @Inject constructor(
    private val calculateQiblaUseCase: CalculateQiblaUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val locationState = MutableStateFlow<QiblaLocationState?>(null)
    private val deviceHeading = MutableStateFlow(0.0)
    private val accuracyLevel = MutableStateFlow(SensorAccuracyLevel.MEDIUM)
    private val hasCompassSensor = MutableStateFlow(true)
    private val isLoading = MutableStateFlow(false)

    val uiState: StateFlow<QiblaUiState> = combine(
        locationState,
        settingsRepository.settingsFlow,
        deviceHeading,
        accuracyLevel,
        combine(hasCompassSensor, isLoading) { sensor, loading -> sensor to loading }
    ) { loc, settings, heading, accuracy, sensorAndLoading ->
        QiblaUiState(
            locationState = loc,
            selectedFallbackCityId = settings.fallbackCityId,
            deviceHeadingDegrees = heading,
            accuracyLevel = accuracy,
            hasCompassSensor = sensorAndLoading.first,
            isLoading = sensorAndLoading.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QiblaUiState()
    )

    init {
        refreshLocation()
    }

    fun refreshLocation() {
        viewModelScope.launch {
            isLoading.value = true
            locationState.value = calculateQiblaUseCase()
            isLoading.value = false
        }
    }

    fun selectFallbackCity(city: FallbackCity?) {
        viewModelScope.launch {
            settingsRepository.setFallbackCityId(city?.id)
            refreshLocation()
        }
    }

    fun updateHeading(azimuthDegrees: Double) {
        deviceHeading.value = ((azimuthDegrees % 360.0) + 360.0) % 360.0
    }

    fun updateAccuracy(level: SensorAccuracyLevel) {
        accuracyLevel.value = level
    }

    fun setSensorAvailable(available: Boolean) {
        hasCompassSensor.value = available
        if (!available) {
            accuracyLevel.value = SensorAccuracyLevel.UNAVAILABLE
        }
    }
}

