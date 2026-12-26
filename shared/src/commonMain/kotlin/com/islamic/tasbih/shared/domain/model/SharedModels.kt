package com.islamic.tasbih.shared.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SharedDhikr(
    val id: Long,
    val text: String,
    val targetCount: Int = 33,
    val currentCount: Int = 0,
    val category: String = "general",
    val isBuiltIn: Boolean = false
)

enum class SharedAdhkarCategory(val key: String, val labelAr: String, val labelEn: String) {
    ALL("all", "الكل", "All"),
    MORNING("morning", "أذكار الصباح", "Morning"),
    EVENING("evening", "أذكار المساء", "Evening"),
    GENERAL("general", "أذكار عامة", "General"),
    CUSTOM("custom", "أذكار مخصصة", "Custom");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

enum class SharedPrayerName(val key: String, val labelAr: String, val labelEn: String) {
    FAJR("fajr", "الفجر", "Fajr"),
    SUNRISE("sunrise", "الشروق", "Sunrise"),
    DHUHR("dhuhr", "الظهر", "Dhuhr"),
    ASR("asr", "العصر", "Asr"),
    MAGHRIB("maghrib", "المغرب", "Maghrib"),
    ISHA("isha", "العشاء", "Isha");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        val obligatory: List<SharedPrayerName> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
        fun fromKey(key: String?): SharedPrayerName? = entries.firstOrNull { it.key == key }
    }
}

@Serializable
data class SharedPrayerTimes(
    val dateKey: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val methodId: Int,
    val locationLabel: String,
    val lastUpdatedMillis: Long
)

enum class SharedPrayerTrackingStatus(val key: String, val labelAr: String, val labelEn: String) {
    PRAYED_ON_TIME("prayed_on_time", "صليت", "Prayed"),
    PRAYED_LATE("prayed_late", "قضاء", "Made up"),
    MISSED("missed", "فاتتني", "Missed"),
    UNLOGGED("unlogged", "غير مسجلة", "Not logged");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromKey(key: String?): SharedPrayerTrackingStatus =
            entries.firstOrNull { it.key == key } ?: UNLOGGED
    }
}

enum class SharedCalculationMethod(val apiId: Int, val labelAr: String, val labelEn: String) {
    AUTO(0, "تلقائي حسب الموقع", "Auto (by location)"),
    UMM_AL_QURA(4, "أم القرى (مكة المكرمة)", "Umm al-Qura (Makkah)"),
    MUSLIM_WORLD_LEAGUE(3, "رابطة العالم الإسلامي", "Muslim World League"),
    EGYPTIAN(5, "الهيئة المصرية العامة", "Egyptian General Authority");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromApiId(id: Int): SharedCalculationMethod =
            entries.firstOrNull { it.apiId == id } ?: AUTO
    }
}

data class SharedHijriDate(
    val day: Int,
    val monthNumber: Int,
    val monthNameAr: String,
    val monthNameEn: String,
    val year: Int,
    val offsetDays: Int
)

enum class SharedAppLanguage(val tag: String, val labelAr: String, val labelEn: String) {
    ARABIC("ar", "العربية", "Arabic"),
    ENGLISH("en", "English", "English"),
    SYSTEM("system", "لغة النظام", "System default");

    companion object {
        fun fromTag(tag: String?): SharedAppLanguage =
            entries.firstOrNull { it.tag == tag } ?: ARABIC
    }
}

data class SharedPresetCity(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val latitude: Double,
    val longitude: Double
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

object SharedPresetCities {
    val all: List<SharedPresetCity> = listOf(
        SharedPresetCity("makkah", "مكة المكرمة", "Makkah", 21.4225, 39.8262),
        SharedPresetCity("madinah", "المدينة المنورة", "Madinah", 24.4672, 39.6112),
        SharedPresetCity("riyadh", "الرياض", "Riyadh", 24.7136, 46.6753),
        SharedPresetCity("jeddah", "جدة", "Jeddah", 21.4858, 39.1925),
        SharedPresetCity("aden", "عدن", "Aden", 12.7855, 45.0187),
        SharedPresetCity("sanaa", "صنعاء", "Sana'a", 15.3694, 44.1910),
        SharedPresetCity("cairo", "القاهرة", "Cairo", 30.0444, 31.2357),
        SharedPresetCity("damascus", "دمشق", "Damascus", 33.5138, 36.2765),
        SharedPresetCity("amman", "عمّان", "Amman", 31.9454, 35.9284),
        SharedPresetCity("dubai", "دبي", "Dubai", 25.2048, 55.2708),
        SharedPresetCity("doha", "الدوحة", "Doha", 25.2854, 51.5310),
        SharedPresetCity("kuwait", "الكويت", "Kuwait", 29.3759, 47.9774),
        SharedPresetCity("istanbul", "إسطنبول", "Istanbul", 41.0082, 28.9784),
        SharedPresetCity("london", "لندن", "London", 51.5074, -0.1278),
        SharedPresetCity("new_york", "نيويورك", "New York", 40.7128, -74.0060)
    )

    fun findById(id: String?): SharedPresetCity =
        all.firstOrNull { it.id == id } ?: all.first()
}

@Serializable
data class SharedDhikrReminder(
    val id: Long,
    val title: String = "",
    val dhikrText: String,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val repeatCountPerDay: Int = 1,
    val intervalMinutes: Int = 120,
    val daysOfWeekMask: Int = ALL_DAYS_MASK,
    val isEnabled: Boolean = true,
    val soundMode: String = SOUND_SYSTEM_DEFAULT
) {
    companion object {
        const val ALL_DAYS_MASK: Int = 0b1111111
        const val SOUND_SYSTEM_DEFAULT = "system_default"
        const val SOUND_APP_CHIME = "app_chime"
        const val SOUND_SILENT = "silent"
    }
}

object SharedBuiltInAdhkar {
    fun defaults(): List<SharedDhikr> = listOf(
        SharedDhikr(1, "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", 33, 0, "general", true),
        SharedDhikr(2, "سُبْحَانَ اللَّهِ", 33, 0, "general", true),
        SharedDhikr(3, "الْحَمْدُ لِلَّهِ", 33, 0, "general", true),
        SharedDhikr(4, "اللَّهُ أَكْبَرُ", 34, 0, "general", true),
        SharedDhikr(5, "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ", 10, 0, "morning", true),
        SharedDhikr(6, "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ", 100, 0, "general", true),
        SharedDhikr(7, "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ", 10, 0, "general", true),
        SharedDhikr(8, "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَىٰ نَفْسِي طَرْفَةَ عَيْنٍ", 1, 0, "evening", true),
        SharedDhikr(9, "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ", 3, 0, "morning", true),
        SharedDhikr(10, "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", 3, 0, "evening", true)
    )
}
