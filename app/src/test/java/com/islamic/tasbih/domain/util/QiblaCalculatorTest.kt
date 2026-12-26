package com.islamic.tasbih.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaCalculatorTest {

    @Test
    fun `bearing from Cairo toward Kaaba is approximately 136 degrees`() {
        val bearing = QiblaCalculator.calculateBearingDegrees(30.0444, 31.2357)
        assertEquals(136.0, bearing, 2.0)
    }

    @Test
    fun `bearing from Riyadh toward Kaaba is approximately 244 degrees`() {
        val bearing = QiblaCalculator.calculateBearingDegrees(24.7136, 46.6753)
        assertEquals(244.0, bearing, 2.5)
    }

    @Test
    fun `bearing from London toward Kaaba is approximately 119 degrees`() {
        val bearing = QiblaCalculator.calculateBearingDegrees(51.5072, -0.1276)
        assertEquals(119.0, bearing, 2.0)
    }

    @Test
    fun `bearing from New York toward Kaaba is approximately 58 degrees`() {
        val bearing = QiblaCalculator.calculateBearingDegrees(40.7128, -74.0060)
        assertEquals(58.5, bearing, 2.0)
    }

    @Test
    fun `bearing from Jakarta toward Kaaba is approximately 295 degrees`() {
        val bearing = QiblaCalculator.calculateBearingDegrees(-6.2088, 106.8456)
        assertEquals(295.0, bearing, 2.0)
    }

    @Test
    fun `shortest angle delta handles 360 degree wraparound`() {
        val turnRight = QiblaCalculator.shortestAngleDelta(350.0, 10.0)
        assertEquals(20.0, turnRight, 0.01)

        val turnLeft = QiblaCalculator.shortestAngleDelta(10.0, 350.0)
        assertEquals(-20.0, turnLeft, 0.01)
    }

    @Test
    fun `distance from Cairo to Kaaba is around 1280 km`() {
        val km = QiblaCalculator.calculateDistanceKm(30.0444, 31.2357)
        assertTrue("Expected ~1280 km, got $km", km in 1200..1360)
    }
}

