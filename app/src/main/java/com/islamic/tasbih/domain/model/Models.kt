package com.islamic.tasbih.domain.model

import androidx.annotation.StringRes
import com.islamic.tasbih.R
import java.time.LocalDate
import java.time.LocalTime

enum class PrayerName(
    val key: String,
    val channelId: String,
    val requestCode: Int,
    val isObligatoryPrayer: Boolean,
    @StringRes val labelRes: Int
) {
    FAJR("fajr", "prayer_fajr_v2", 1001, true, R.string.prayer_fajr),
    SUNRISE("sunrise", "", 0, false, R.string.prayer_sunrise),
    DHUHR("dhuhr", "prayer_dhuhr_v2", 1002, true, R.string.prayer_dhuhr),
    ASR("asr", "prayer_asr_v2", 1003, true, R.string.prayer_asr),
    MAGHRIB("maghrib", "prayer_maghrib_v2", 1004, true, R.string.prayer_maghrib),
    ISHA("isha", "prayer_isha_v2", 1005, true, R.string.prayer_isha);

    val trackingReminderRequestCode: Int
        get() = if (requestCode > 0) requestCode + 1000 else 0

    companion object {
        val obligatoryPrayers: List<PrayerName> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)

        fun fromKey(key: String?): PrayerName? = entries.firstOrNull { it.key == key }
    }
}

enum class CalculationMethodOption(
    val apiId: Int,
    @StringRes val labelRes: Int
) {
    AUTO(-1, R.string.method_auto),
    UMM_AL_QURA(4, R.string.method_umm_al_qura),
    MUSLIM_WORLD_LEAGUE(3, R.string.method_mwl),
    EGYPTIAN(5, R.string.method_egypt),
    KARACHI(1, R.string.method_karachi),
    ISNA(2, R.string.method_isna);

    fun toApiQueryParam(): Int? = if (apiId < 0) null else apiId

    companion object {
        fun fromApiId(id: Int): CalculationMethodOption =
            entries.firstOrNull { it.apiId == id } ?: AUTO
    }
}

enum class AdhkarCategory(
    val key: String,
    @StringRes val labelRes: Int
) {
    ALL("all", R.string.category_all),
    MORNING("morning", R.string.category_morning),
    EVENING("evening", R.string.category_evening),
    GENERAL("general", R.string.category_general),
    CUSTOM("custom", R.string.category_custom);

    companion object {
        val selectableCategories: List<AdhkarCategory> = listOf(GENERAL, MORNING, EVENING, CUSTOM)

        fun fromKey(key: String): AdhkarCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GENERAL
    }
}

enum class AppLanguage(val tag: String, @StringRes val labelRes: Int) {
    ARABIC("ar", R.string.lang_arabic),
    ENGLISH("en", R.string.lang_english),
    SYSTEM("system", R.string.lang_system);

    companion object {
        fun fromTag(tag: String): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: ARABIC
    }
}

data class PrayerTimeItem(
    val name: PrayerName,
    val formattedTime: String,
    val time: LocalTime,
    val isNext: Boolean,
    val isAlertEnabled: Boolean
)

data class NextPrayerCountdown(
    val prayer: PrayerName,
    val targetTimeFormatted: String,
    val remainingHours: Long,
    val remainingMinutes: Long,
    val isTomorrow: Boolean
)

data class PrayerTimesDay(
    val dateKey: String,
    val items: List<PrayerTimeItem>,
    val nextPrayer: NextPrayerCountdown?,
    val methodId: Int,
    val methodName: String,
    val locationLabel: String,
    val fetchedAtMillis: Long,
    val isFromCacheFallback: Boolean = false
)

data class HijriDateInfo(
    val day: Int,
    val monthNumber: Int,
    val monthNameAr: String,
    val monthNameEn: String,
    val year: Int,
    val gregorianDate: LocalDate,
    val dayOffset: Int
)

enum class SensorAccuracyLevel {
    HIGH,
    MEDIUM,
    LOW,
    UNAVAILABLE
}

data class FallbackCity(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val countryEn: String,
    val latitude: Double,
    val longitude: Double
)

data class LocationCoordinates(
    val latitude: Double,
    val longitude: Double,
    val label: String,
    val isManualCity: Boolean = false,
    val cityQueryName: String? = null,
    val countryQueryName: String? = null
)

enum class PrayerTrackingStatus(
    val key: String,
    @StringRes val labelRes: Int
) {
    NOT_LOGGED("not_logged", R.string.prayer_status_not_logged),
    PRAYED_ON_TIME("prayed_on_time", R.string.prayer_status_on_time),
    PRAYED_LATE("prayed_late", R.string.prayer_status_late),
    MISSED("missed", R.string.prayer_status_missed);

    val isCompleted: Boolean
        get() = this == PRAYED_ON_TIME || this == PRAYED_LATE

    companion object {
        fun fromKey(key: String?): PrayerTrackingStatus =
            entries.firstOrNull { it.key == key } ?: NOT_LOGGED
    }
}

enum class TrackingPeriodType {
    WEEKLY,
    MONTHLY
}

enum class QuranViewMode(val key: String, @StringRes val labelRes: Int) {
    MUSHAF_PAGE("mushaf_page", R.string.quran_mode_mushaf_page),
    VERSE_LIST("verse_list", R.string.quran_mode_verse_list);

    companion object {
        fun fromKey(key: String?): QuranViewMode =
            entries.firstOrNull { it.key == key } ?: MUSHAF_PAGE
    }
}

enum class QuranThemeMode(val key: String, @StringRes val labelRes: Int) {
    CLASSIC_MUSHAF("classic", R.string.quran_theme_classic),
    LIGHT("light", R.string.quran_theme_light),
    SEPIA("sepia", R.string.quran_theme_sepia),
    NIGHT("night", R.string.quran_theme_night);

    companion object {
        fun fromKey(key: String?): QuranThemeMode =
            entries.firstOrNull { it.key == key } ?: CLASSIC_MUSHAF
    }
}

enum class QuranScriptMode(val key: String, @StringRes val labelRes: Int) {
    UTHMANI("uthmani", R.string.quran_script_uthmani),
    IMLAEI("imlaei", R.string.quran_script_imlaei);

    companion object {
        fun fromKey(key: String?): QuranScriptMode =
            entries.firstOrNull { it.key == key } ?: UTHMANI
    }
}

enum class QuranLineSpacing(
    val key: String,
    val multiplier: Float,
    @StringRes val labelRes: Int
) {
    COMPACT("compact", 1.7f, R.string.quran_spacing_compact),
    COMFORTABLE("comfortable", 2.05f, R.string.quran_spacing_comfortable),
    WIDE("wide", 2.4f, R.string.quran_spacing_wide);

    companion object {
        fun fromKey(key: String?): QuranLineSpacing =
            entries.firstOrNull { it.key == key } ?: COMFORTABLE
    }
}

enum class AdhanSoundOption(
    val key: String,
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int
) {
    ADHAN_VOICE("adhan_voice", R.string.settings_adhan_sound_voice, R.string.settings_adhan_sound_voice_desc),
    SHORT_CHIME("short_chime", R.string.settings_adhan_sound_chime, R.string.settings_adhan_sound_chime_desc);

    companion object {
        fun fromKey(key: String?): AdhanSoundOption =
            entries.firstOrNull { it.key == key } ?: ADHAN_VOICE
    }
}

enum class QuranLaunchTarget {
    RESUME_STOP_MARK,
    OPEN_DAILY_WIRD
}

data class AppDeepLinkRequest(
    val route: String,
    val prayerSubTab: Int? = null,
    val quranTarget: QuranLaunchTarget? = null,
    val nonce: Long = System.nanoTime()
)

data class DailyQuranWirdSlice(
    val startAyah: QuranAyah,
    val endAyah: QuranAyah,
    val ayahs: List<QuranAyah>,
    val nextCursorAyahId: Int,
    val totalAyahsInMushaf: Int,
    val completionPercent: Int
)

data class UserSettings(
    val activeDhikrId: Long = -1L,
    val soundClickEnabled: Boolean = false,
    val hapticEnabled: Boolean = true,
    val showWelcome: Boolean = true,
    val accessibilityMode: Boolean = false,
    val dhikrSpeakOnTap: Boolean = true,
    val calculationMethod: CalculationMethodOption = CalculationMethodOption.AUTO,
    val hijriDayOffset: Int = 0,
    val adhanNotificationsEnabled: Boolean = true,
    val adhanSoundOption: AdhanSoundOption = AdhanSoundOption.ADHAN_VOICE,
    val prayerTrackingReminderEnabled: Boolean = true,
    val enabledPrayers: Map<PrayerName, Boolean> = PrayerName.obligatoryPrayers.associateWith { true },
    val appLanguage: AppLanguage = AppLanguage.ARABIC,
    val fallbackCityId: String? = null,
    val quranViewMode: QuranViewMode = QuranViewMode.MUSHAF_PAGE,
    val quranTheme: QuranThemeMode = QuranThemeMode.CLASSIC_MUSHAF,
    val quranScriptMode: QuranScriptMode = QuranScriptMode.UTHMANI,
    val quranFontSizeSp: Float = 24f,
    val quranLineSpacing: QuranLineSpacing = QuranLineSpacing.COMFORTABLE,
    val quranLastPage: Int = 1,
    val quranLastSurah: Int = 1,
    val quranLastAyah: Int = 1,
    val quranStopPage: Int = 1,
    val quranStopSurah: Int = 1,
    val quranStopAyah: Int = 1,
    val quranStopSurahNameAr: String = "",
    val quranStopUpdatedAtMillis: Long = 0L,
    val quranWirdEnabled: Boolean = true,
    val quranWirdHour: Int = 8,
    val quranWirdMinute: Int = 0,
    val quranWirdAyahCount: Int = 10,
    val quranWirdCursorAyahId: Int = 1,
    val quranWirdLastCompletedDateIso: String? = null
) {
    val hasQuranStopMark: Boolean
        get() = quranStopUpdatedAtMillis > 0L
}

