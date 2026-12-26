package com.islamic.tasbih.data.repository

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.islamic.tasbih.domain.model.AdhanSoundOption
import com.islamic.tasbih.domain.model.AppLanguage
import com.islamic.tasbih.domain.model.CalculationMethodOption
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.QuranLineSpacing
import com.islamic.tasbih.domain.model.QuranScriptMode
import com.islamic.tasbih.domain.model.QuranThemeMode
import com.islamic.tasbih.domain.model.QuranViewMode
import com.islamic.tasbih.domain.model.UserSettings
import com.islamic.tasbih.domain.util.HijriConverter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tasbih_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    object Keys {
        val ACTIVE_DHIKR_ID = longPreferencesKey("active_dhikr_id")
        val SOUND_CLICK_ENABLED = booleanPreferencesKey("sound_click_enabled")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val WELCOME_SHOWN = booleanPreferencesKey("welcome_shown_permanently")
        val ACCESSIBILITY_MODE = booleanPreferencesKey("accessibility_mode")
        val DHIKR_SPEAK_ON_TAP = booleanPreferencesKey("dhikr_speak_on_tap")
        val CALCULATION_METHOD = intPreferencesKey("calculation_method")
        val HIJRI_OFFSET = intPreferencesKey("hijri_day_offset") // -2..+2
        val ADHAN_MASTER_ENABLED = booleanPreferencesKey("adhan_notifications_enabled")
        val ADHAN_SOUND_OPTION = stringPreferencesKey("adhan_sound_option")
        val PRAYER_TRACKING_REMINDER_ENABLED = booleanPreferencesKey("prayer_tracking_reminder_enabled")
        val PRAYER_FAJR_ENABLED = booleanPreferencesKey("prayer_alert_fajr")
        val PRAYER_DHUHR_ENABLED = booleanPreferencesKey("prayer_alert_dhuhr")
        val PRAYER_ASR_ENABLED = booleanPreferencesKey("prayer_alert_asr")
        val PRAYER_MAGHRIB_ENABLED = booleanPreferencesKey("prayer_alert_maghrib")
        val PRAYER_ISHA_ENABLED = booleanPreferencesKey("prayer_alert_isha")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FALLBACK_CITY_ID = stringPreferencesKey("fallback_city_id")
        val INITIAL_LOCALE_APPLIED = booleanPreferencesKey("initial_locale_applied")
        val QURAN_VIEW_MODE = stringPreferencesKey("quran_view_mode")
        val QURAN_THEME = stringPreferencesKey("quran_theme")
        val QURAN_SCRIPT_MODE = stringPreferencesKey("quran_script_mode")
        val QURAN_FONT_SIZE_SP = floatPreferencesKey("quran_font_size_sp")
        val QURAN_LINE_SPACING = stringPreferencesKey("quran_line_spacing")
        val QURAN_LAST_PAGE = intPreferencesKey("quran_last_page")
        val QURAN_LAST_SURAH = intPreferencesKey("quran_last_surah")
        val QURAN_LAST_AYAH = intPreferencesKey("quran_last_ayah")
        val QURAN_STOP_PAGE = intPreferencesKey("quran_stop_page")
        val QURAN_STOP_SURAH = intPreferencesKey("quran_stop_surah")
        val QURAN_STOP_AYAH = intPreferencesKey("quran_stop_ayah")
        val QURAN_STOP_SURAH_NAME = stringPreferencesKey("quran_stop_surah_name")
        val QURAN_STOP_UPDATED_AT = longPreferencesKey("quran_stop_updated_at")
        val QURAN_WIRD_ENABLED = booleanPreferencesKey("quran_wird_enabled")
        val QURAN_WIRD_HOUR = intPreferencesKey("quran_wird_hour")
        val QURAN_WIRD_MINUTE = intPreferencesKey("quran_wird_minute")
        val QURAN_WIRD_AYAH_COUNT = intPreferencesKey("quran_wird_ayah_count")
        val QURAN_WIRD_CURSOR_AYAH_ID = intPreferencesKey("quran_wird_cursor_ayah_id")
        val QURAN_WIRD_LAST_COMPLETED_DATE = stringPreferencesKey("quran_wird_last_completed_date")

        fun prayerKey(prayer: PrayerName): Preferences.Key<Boolean> = when (prayer) {
            PrayerName.FAJR -> PRAYER_FAJR_ENABLED
            PrayerName.DHUHR -> PRAYER_DHUHR_ENABLED
            PrayerName.ASR -> PRAYER_ASR_ENABLED
            PrayerName.MAGHRIB -> PRAYER_MAGHRIB_ENABLED
            PrayerName.ISHA -> PRAYER_ISHA_ENABLED
            PrayerName.SUNRISE -> PRAYER_FAJR_ENABLED
        }
    }

    private val _systemTalkBackActive = MutableStateFlow(isSystemTalkBackCurrentlyActive())
    val systemTalkBackActive: StateFlow<Boolean> = _systemTalkBackActive.asStateFlow()

    init {
        val am = context.getSystemService(AccessibilityManager::class.java)
        am?.addTouchExplorationStateChangeListener { enabled ->
            _systemTalkBackActive.value = enabled
        }
    }

    fun refreshSystemAccessibilityState() {
        _systemTalkBackActive.value = isSystemTalkBackCurrentlyActive()
    }

    val settingsFlow: Flow<UserSettings> = combine(
        context.dataStore.data,
        systemTalkBackActive
    ) { prefs, talkBackActive ->
        val enabledMap = PrayerName.obligatoryPrayers.associateWith { prayer ->
            prefs[Keys.prayerKey(prayer)] ?: true
        }
        val haptics = prefs[Keys.HAPTICS_ENABLED] ?: prefs[Keys.HAPTIC_ENABLED] ?: true
        val welcomeShownPermanently = prefs[Keys.WELCOME_SHOWN] ?: false
        val accessibilityOverride = prefs[Keys.ACCESSIBILITY_MODE]

        UserSettings(
            activeDhikrId = prefs[Keys.ACTIVE_DHIKR_ID] ?: -1L,
            soundClickEnabled = prefs[Keys.SOUND_CLICK_ENABLED] ?: false,
            hapticEnabled = haptics,
            showWelcome = !welcomeShownPermanently,
            accessibilityMode = accessibilityOverride ?: talkBackActive,
            dhikrSpeakOnTap = prefs[Keys.DHIKR_SPEAK_ON_TAP] ?: true,
            calculationMethod = CalculationMethodOption.fromApiId(
                prefs[Keys.CALCULATION_METHOD] ?: CalculationMethodOption.AUTO.apiId
            ),
            hijriDayOffset = HijriConverter.clampOffset(prefs[Keys.HIJRI_OFFSET] ?: 0),
            adhanNotificationsEnabled = prefs[Keys.ADHAN_MASTER_ENABLED] ?: true,
            adhanSoundOption = AdhanSoundOption.fromKey(prefs[Keys.ADHAN_SOUND_OPTION]),
            prayerTrackingReminderEnabled = prefs[Keys.PRAYER_TRACKING_REMINDER_ENABLED] ?: true,
            enabledPrayers = enabledMap,
            appLanguage = AppLanguage.fromTag(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.ARABIC.tag),
            fallbackCityId = prefs[Keys.FALLBACK_CITY_ID],
            quranViewMode = QuranViewMode.fromKey(prefs[Keys.QURAN_VIEW_MODE]),
            quranTheme = QuranThemeMode.fromKey(prefs[Keys.QURAN_THEME]),
            quranScriptMode = QuranScriptMode.fromKey(prefs[Keys.QURAN_SCRIPT_MODE]),
            quranFontSizeSp = (prefs[Keys.QURAN_FONT_SIZE_SP] ?: 24f).coerceIn(16f, 40f),
            quranLineSpacing = QuranLineSpacing.fromKey(prefs[Keys.QURAN_LINE_SPACING]),
            quranLastPage = (prefs[Keys.QURAN_LAST_PAGE] ?: 1).coerceIn(1, 604),
            quranLastSurah = (prefs[Keys.QURAN_LAST_SURAH] ?: 1).coerceIn(1, 114),
            quranLastAyah = (prefs[Keys.QURAN_LAST_AYAH] ?: 1).coerceAtLeast(1),
            quranStopPage = (prefs[Keys.QURAN_STOP_PAGE] ?: 1).coerceIn(1, 604),
            quranStopSurah = (prefs[Keys.QURAN_STOP_SURAH] ?: 1).coerceIn(1, 114),
            quranStopAyah = (prefs[Keys.QURAN_STOP_AYAH] ?: 1).coerceAtLeast(1),
            quranStopSurahNameAr = prefs[Keys.QURAN_STOP_SURAH_NAME].orEmpty(),
            quranStopUpdatedAtMillis = prefs[Keys.QURAN_STOP_UPDATED_AT] ?: 0L,
            quranWirdEnabled = prefs[Keys.QURAN_WIRD_ENABLED] ?: true,
            quranWirdHour = (prefs[Keys.QURAN_WIRD_HOUR] ?: 8).coerceIn(0, 23),
            quranWirdMinute = (prefs[Keys.QURAN_WIRD_MINUTE] ?: 0).coerceIn(0, 59),
            quranWirdAyahCount = (prefs[Keys.QURAN_WIRD_AYAH_COUNT] ?: 10).coerceIn(1, 50),
            quranWirdCursorAyahId = (prefs[Keys.QURAN_WIRD_CURSOR_AYAH_ID] ?: 1).coerceIn(1, 6236),
            quranWirdLastCompletedDateIso = prefs[Keys.QURAN_WIRD_LAST_COMPLETED_DATE]
        )
    }

    val hapticsEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[Keys.HAPTICS_ENABLED] ?: prefs[Keys.HAPTIC_ENABLED] ?: true }
        .distinctUntilChanged()

    val showWelcome: Flow<Boolean> = context.dataStore.data
        .map { prefs -> !(prefs[Keys.WELCOME_SHOWN] ?: false) }
        .distinctUntilChanged()

    val accessibilityMode: Flow<Boolean> = combine(
        context.dataStore.data,
        systemTalkBackActive
    ) { prefs, talkBackActive ->
        prefs[Keys.ACCESSIBILITY_MODE] ?: talkBackActive
    }.distinctUntilChanged()

    fun isSystemTalkBackCurrentlyActive(): Boolean {
        val am = context.getSystemService(AccessibilityManager::class.java)
        return am?.isTouchExplorationEnabled == true
    }

    suspend fun getSnapshot(): UserSettings = settingsFlow.first()

    suspend fun setActiveDhikrId(id: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_DHIKR_ID] = id }
    }

    suspend fun setSoundClickEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_CLICK_ENABLED] = enabled }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setWelcomeShownPermanently(shownPermanently: Boolean) {
        context.dataStore.edit { it[Keys.WELCOME_SHOWN] = shownPermanently }
    }

    suspend fun setShowWelcome(show: Boolean) {
        context.dataStore.edit { it[Keys.WELCOME_SHOWN] = !show }
    }

    suspend fun setAccessibilityMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ACCESSIBILITY_MODE] = enabled }
    }

    suspend fun setDhikrSpeakOnTap(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DHIKR_SPEAK_ON_TAP] = enabled }
    }

    suspend fun setCalculationMethod(method: CalculationMethodOption) {
        context.dataStore.edit { it[Keys.CALCULATION_METHOD] = method.apiId }
    }

    suspend fun setHijriOffset(offset: Int) {
        context.dataStore.edit { it[Keys.HIJRI_OFFSET] = HijriConverter.clampOffset(offset) }
    }

    suspend fun setAdhanMasterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ADHAN_MASTER_ENABLED] = enabled }
    }

    suspend fun setAdhanSoundOption(option: AdhanSoundOption) {
        context.dataStore.edit { it[Keys.ADHAN_SOUND_OPTION] = option.key }
    }

    suspend fun setPrayerTrackingReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_TRACKING_REMINDER_ENABLED] = enabled }
    }

    suspend fun setQuranViewMode(mode: QuranViewMode) {
        context.dataStore.edit { it[Keys.QURAN_VIEW_MODE] = mode.key }
    }

    suspend fun setQuranTheme(theme: QuranThemeMode) {
        context.dataStore.edit { it[Keys.QURAN_THEME] = theme.key }
    }

    suspend fun setQuranScriptMode(scriptMode: QuranScriptMode) {
        context.dataStore.edit { it[Keys.QURAN_SCRIPT_MODE] = scriptMode.key }
    }

    suspend fun setQuranFontSizeSp(fontSizeSp: Float) {
        context.dataStore.edit { it[Keys.QURAN_FONT_SIZE_SP] = fontSizeSp.coerceIn(16f, 40f) }
    }

    suspend fun setQuranLineSpacing(spacing: QuranLineSpacing) {
        context.dataStore.edit { it[Keys.QURAN_LINE_SPACING] = spacing.key }
    }

    suspend fun setQuranLastPosition(page: Int, surah: Int, ayah: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QURAN_LAST_PAGE] = page.coerceIn(1, 604)
            prefs[Keys.QURAN_LAST_SURAH] = surah.coerceIn(1, 114)
            prefs[Keys.QURAN_LAST_AYAH] = ayah.coerceAtLeast(1)
        }
    }

    suspend fun setQuranStopMark(page: Int, surah: Int, ayah: Int, surahNameAr: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QURAN_STOP_PAGE] = page.coerceIn(1, 604)
            prefs[Keys.QURAN_STOP_SURAH] = surah.coerceIn(1, 114)
            prefs[Keys.QURAN_STOP_AYAH] = ayah.coerceAtLeast(1)
            prefs[Keys.QURAN_STOP_SURAH_NAME] = surahNameAr
            prefs[Keys.QURAN_STOP_UPDATED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun clearQuranStopMark() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.QURAN_STOP_PAGE)
            prefs.remove(Keys.QURAN_STOP_SURAH)
            prefs.remove(Keys.QURAN_STOP_AYAH)
            prefs.remove(Keys.QURAN_STOP_SURAH_NAME)
            prefs.remove(Keys.QURAN_STOP_UPDATED_AT)
        }
    }

    suspend fun setQuranWirdEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QURAN_WIRD_ENABLED] = enabled }
    }

    suspend fun setQuranWirdTime(hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QURAN_WIRD_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.QURAN_WIRD_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setQuranWirdAyahCount(count: Int) {
        context.dataStore.edit { it[Keys.QURAN_WIRD_AYAH_COUNT] = count.coerceIn(1, 50) }
    }

    suspend fun setQuranWirdCursorAyahId(ayahId: Int) {
        context.dataStore.edit { it[Keys.QURAN_WIRD_CURSOR_AYAH_ID] = ayahId.coerceIn(1, 6236) }
    }

    suspend fun completeDailyWird(nextCursorAyahId: Int, completedDateIso: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QURAN_WIRD_CURSOR_AYAH_ID] = nextCursorAyahId.coerceIn(1, 6236)
            prefs[Keys.QURAN_WIRD_LAST_COMPLETED_DATE] = completedDateIso
        }
    }

    suspend fun setPrayerAlertEnabled(prayer: PrayerName, enabled: Boolean) {
        if (!prayer.isObligatoryPrayer) return
        context.dataStore.edit { it[Keys.prayerKey(prayer)] = enabled }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language.tag }
    }

    suspend fun setFallbackCityId(cityId: String?) {
        context.dataStore.edit { prefs ->
            if (cityId == null) prefs.remove(Keys.FALLBACK_CITY_ID)
            else prefs[Keys.FALLBACK_CITY_ID] = cityId
        }
    }

    suspend fun markInitialLocaleApplied(): Boolean {
        var wasAlreadyApplied = false
        context.dataStore.edit { prefs ->
            wasAlreadyApplied = prefs[Keys.INITIAL_LOCALE_APPLIED] ?: false
            if (!wasAlreadyApplied) {
                prefs[Keys.INITIAL_LOCALE_APPLIED] = true
            }
        }
        return !wasAlreadyApplied
    }
}
