package com.islamic.tasbih.domain.usecase

import com.islamic.tasbih.data.repository.DeviceLocationResult
import com.islamic.tasbih.data.repository.LocationRepository
import com.islamic.tasbih.domain.util.QiblaCalculator
import javax.inject.Inject
import javax.inject.Singleton

sealed class QiblaLocationState {
    data class Ready(
        val bearingDegrees: Double,
        val distanceKm: Int,
        val locationLabel: String,
        val isManualCity: Boolean
    ) : QiblaLocationState()

    data object PermissionDenied : QiblaLocationState()
    data object Unavailable : QiblaLocationState()
}

@Singleton
class CalculateQiblaUseCase @Inject constructor(
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(): QiblaLocationState {
        return when (val result = locationRepository.resolveLocation()) {
            is DeviceLocationResult.Available -> {
                val coords = result.coordinates
                QiblaLocationState.Ready(
                    bearingDegrees = QiblaCalculator.calculateBearingDegrees(
                        latitude = coords.latitude,
                        longitude = coords.longitude
                    ),
                    distanceKm = QiblaCalculator.calculateDistanceKm(
                        latitude = coords.latitude,
                        longitude = coords.longitude
                    ),
                    locationLabel = coords.label,
                    isManualCity = coords.isManualCity
                )
            }
            DeviceLocationResult.PermissionDenied -> QiblaLocationState.PermissionDenied
            DeviceLocationResult.Unavailable -> QiblaLocationState.Unavailable
        }
    }
}

