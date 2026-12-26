package com.islamic.tasbih.shared.domain.util

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object SharedQiblaCalculator {
    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262

    private fun Double.toRadians(): Double = this * PI / 180.0
    private fun Double.toDegrees(): Double = this * 180.0 / PI

    /** Great-circle bearing in degrees [0, 360) clockwise from true North toward the Kaaba. */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = latitude.toRadians()
        val lat2 = KAABA_LAT.toRadians()
        val deltaLon = (KAABA_LON - longitude).toRadians()
        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
        return (atan2(y, x).toDegrees() + 360.0) % 360.0
    }

    fun normalizeDegrees(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    fun relativeQiblaAngle(qiblaBearing: Double, deviceAzimuth: Double): Double =
        normalizeDegrees(qiblaBearing - deviceAzimuth)
}
