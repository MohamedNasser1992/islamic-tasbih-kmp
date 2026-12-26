package com.islamic.tasbih.domain.util

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes great-circle Qibla bearing and distance from any coordinate toward the Holy Kaaba.
 */
object QiblaCalculator {
    const val KAABA_LATITUDE = 21.4225
    const val KAABA_LONGITUDE = 39.8262
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Returns clockwise bearing in degrees [0, 360) from True North toward the Kaaba.
     * Formula:
     *   bearing = atan2(
     *       sin(deltaLon) * cos(lat2),
     *       cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
     *   )
     */
    fun calculateBearingDegrees(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)
        val lon2 = Math.toRadians(KAABA_LONGITUDE)
        val deltaLon = lon2 - lon1

        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)

        if (y == 0.0 && x == 0.0) return 0.0
        val deg = Math.toDegrees(atan2(y, x))
        return ((deg % 360.0) + 360.0) % 360.0
    }

    /**
     * Returns shortest signed angle in [-180, +180] from current device heading to target Qibla bearing.
     * Positive means turn clockwise (right); negative means turn counter-clockwise (left).
     */
    fun shortestAngleDelta(currentHeadingDeg: Double, qiblaBearingDeg: Double): Double {
        val diff = ((qiblaBearingDeg - currentHeadingDeg + 540.0) % 360.0) - 180.0
        return diff
    }

    /**
     * Haversine distance in kilometers to the Kaaba.
     */
    fun calculateDistanceKm(latitude: Double, longitude: Double): Int {
        val dLat = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLon = Math.toRadians(KAABA_LONGITUDE - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (EARTH_RADIUS_KM * c).roundToInt()
    }
}

