package com.islamic.tasbih.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.LocationCoordinates
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.LocaleHelper
import com.islamic.tasbih.domain.util.PresetCities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

sealed class DeviceLocationResult {
    data class Available(val coordinates: LocationCoordinates) : DeviceLocationResult()
    data object PermissionDenied : DeviceLocationResult()
    data object Unavailable : DeviceLocationResult()
}

@Singleton
class LocationRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(context) }

    fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isSystemLocationEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return runCatching {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
    }

    /**
     * Resolves current coarse coordinates on demand without persisting GPS history.
     * Falls back to user-selected manual city if configured.
     */
    suspend fun resolveLocation(): DeviceLocationResult {
        val settings = settingsRepository.getSnapshot()
        val (resContext, locale) = LocaleHelper.localizedContextAndLocale(context, settings.appLanguage)
        val manualCity = PresetCities.findById(settings.fallbackCityId)
        if (manualCity != null) {
            val label = if (ArabicFormatter.isArabicLocale(locale)) {
                manualCity.nameAr
            } else {
                manualCity.nameEn
            }
            return DeviceLocationResult.Available(
                LocationCoordinates(
                    latitude = manualCity.latitude,
                    longitude = manualCity.longitude,
                    label = label,
                    isManualCity = true,
                    cityQueryName = manualCity.nameEn,
                    countryQueryName = manualCity.countryEn
                )
            )
        }

        if (!hasCoarseLocationPermission()) {
            return DeviceLocationResult.PermissionDenied
        }

        val location = fetchCoarseLocation()
        if (location != null) {
            return DeviceLocationResult.Available(
                LocationCoordinates(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    label = resContext.getString(R.string.prayer_location_current),
                    isManualCity = false
                )
            )
        }

        return DeviceLocationResult.Unavailable
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchCoarseLocation(): Location? {
        // Try FusedLocationProviderClient current coarse location first
        val cts = CancellationTokenSource()
        val fusedCurrent = withTimeoutOrNull(8_000L) {
            runCatching {
                fusedClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cts.token
                ).awaitResult()
            }.getOrNull()
        }
        cts.cancel()
        if (fusedCurrent != null) return fusedCurrent

        // Try Fused lastLocation
        val fusedLast = withTimeoutOrNull(3_000L) {
            runCatching { fusedClient.lastLocation.awaitResult() }.getOrNull()
        }
        if (fusedLast != null) return fusedLast

        // Fallback to framework LocationManager (useful on AOSP emulators without Play Services)
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        return runCatching {
            manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: manager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                ?: manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        }.getOrNull()
    }

    private suspend fun <T> Task<T>.awaitResult(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener {
            if (cont.isActive) cont.resume(null)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.resume(null)
        }
    }
}

