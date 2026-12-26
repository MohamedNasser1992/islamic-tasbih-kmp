package com.islamic.tasbih.domain.util

import com.islamic.tasbih.domain.model.FallbackCity

/**
 * Curated offline list of major cities for fallback when location services/permission
 * are unavailable. Avoids external geocoding API calls to preserve user privacy.
 */
object PresetCities {
    val all: List<FallbackCity> = listOf(
        FallbackCity("makkah", "مكة المكرمة", "Makkah", "Saudi Arabia", 21.4225, 39.8262),
        FallbackCity("madinah", "المدينة المنورة", "Madinah", "Saudi Arabia", 24.4672, 39.6112),
        FallbackCity("riyadh", "الرياض", "Riyadh", "Saudi Arabia", 24.7136, 46.6753),
        FallbackCity("jeddah", "جدة", "Jeddah", "Saudi Arabia", 21.4858, 39.1925),
        FallbackCity("cairo", "القاهرة", "Cairo", "Egypt", 30.0444, 31.2357),
        FallbackCity("alexandria", "الإسكندرية", "Alexandria", "Egypt", 31.2001, 29.9187),
        FallbackCity("jerusalem", "القدس", "Jerusalem", "Palestine", 31.7683, 35.2137),
        FallbackCity("amman", "عمّان", "Amman", "Jordan", 31.9454, 35.9284),
        FallbackCity("dubai", "دبي", "Dubai", "UAE", 25.2048, 55.2708),
        FallbackCity("abudhabi", "أبوظبي", "Abu Dhabi", "UAE", 24.4539, 54.3773),
        FallbackCity("doha", "الدوحة", "Doha", "Qatar", 25.2854, 51.5310),
        FallbackCity("kuwait", "مدينة الكويت", "Kuwait City", "Kuwait", 29.3759, 47.9774),
        FallbackCity("muscat", "مسقط", "Muscat", "Oman", 23.5880, 58.3829),
        FallbackCity("manama", "المنامة", "Manama", "Bahrain", 26.2285, 50.5860),
        FallbackCity("baghdad", "بغداد", "Baghdad", "Iraq", 33.3152, 44.3661),
        FallbackCity("damascus", "دمشق", "Damascus", "Syria", 33.5138, 36.2765),
        FallbackCity("beirut", "بيروت", "Beirut", "Lebanon", 33.8938, 35.5018),
        FallbackCity("casablanca", "الدار البيضاء", "Casablanca", "Morocco", 33.5731, -7.5898),
        FallbackCity("rabat", "الرباط", "Rabat", "Morocco", 34.0209, -6.8416),
        FallbackCity("tunis", "تونس", "Tunis", "Tunisia", 36.8065, 10.1815),
        FallbackCity("algiers", "الجزائر", "Algiers", "Algeria", 36.7538, 3.0588),
        FallbackCity("tripoli", "طرابلس", "Tripoli", "Libya", 32.8872, 13.1913),
        FallbackCity("khartoum", "الخرطوم", "Khartoum", "Sudan", 15.5007, 32.5599),
        FallbackCity("sanaa", "صنعاء", "Sana'a", "Yemen", 15.3694, 44.1910),
        FallbackCity("istanbul", "إسطنبول", "Istanbul", "Turkey", 41.0082, 28.9784),
        FallbackCity("jakarta", "جاكرتا", "Jakarta", "Indonesia", -6.2088, 106.8456),
        FallbackCity("kualalumpur", "كوالالمبور", "Kuala Lumpur", "Malaysia", 3.1390, 101.6869),
        FallbackCity("karachi", "كراتشي", "Karachi", "Pakistan", 24.8607, 67.0011),
        FallbackCity("dhaka", "دكا", "Dhaka", "Bangladesh", 23.8103, 90.4125),
        FallbackCity("london", "لندن", "London", "United Kingdom", 51.5072, -0.1276),
        FallbackCity("paris", "باريس", "Paris", "France", 48.8566, 2.3522),
        FallbackCity("berlin", "برلين", "Berlin", "Germany", 52.5200, 13.4050),
        FallbackCity("newyork", "نيويورك", "New York", "United States", 40.7128, -74.0060),
        FallbackCity("toronto", "تورنتو", "Toronto", "Canada", 43.6532, -79.3832)
    )

    fun findById(id: String?): FallbackCity? =
        all.firstOrNull { it.id == id }
}

