package com.islamic.tasbih.shared.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.islamic.tasbih.shared.currentTimeMillis
import com.islamic.tasbih.shared.domain.model.SharedAppLanguage
import com.islamic.tasbih.shared.domain.model.SharedBuiltInAdhkar
import com.islamic.tasbih.shared.domain.model.SharedCalculationMethod
import com.islamic.tasbih.shared.domain.model.SharedDhikr
import com.islamic.tasbih.shared.domain.model.SharedDhikrReminder
import com.islamic.tasbih.shared.domain.model.SharedPrayerName
import com.islamic.tasbih.shared.domain.model.SharedPrayerTimes
import com.islamic.tasbih.shared.domain.model.SharedPrayerTrackingStatus
import com.islamic.tasbih.shared.domain.util.SharedHijriConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class SharedAppSnapshot(
    val mainCount: Int = 0,
    val dailyGoal: Int = 33,
    val todayTotal: Int = 0,
    val activeDhikrId: Long = -1L,
    val adhkar: List<SharedDhikr> = SharedBuiltInAdhkar.defaults(),
    val reminders: List<SharedDhikrReminder> = emptyList(),
    val cachedPrayerTimes: SharedPrayerTimes? = null,
    val prayerLogs: Map<String, String> = emptyMap(),
    val selectedCityId: String = "makkah",
    val calculationMethod: SharedCalculationMethod = SharedCalculationMethod.AUTO,
    val hijriOffset: Int = 0,
    val appLanguage: SharedAppLanguage = SharedAppLanguage.ARABIC,
    val hapticsEnabled: Boolean = true,
    val speakOnTap: Boolean = true
)

class SharedTasbihStore(
    private val dataStore: DataStore<Preferences>
) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val MAIN_COUNT = intPreferencesKey("kmp_main_count")
        val DAILY_GOAL = intPreferencesKey("kmp_daily_goal")
        val TODAY_TOTAL = intPreferencesKey("kmp_today_total")
        val ACTIVE_DHIKR_ID = longPreferencesKey("kmp_active_dhikr_id")
        val ADHKAR_JSON = stringPreferencesKey("kmp_adhkar_json")
        val REMINDERS_JSON = stringPreferencesKey("kmp_reminders_json")
        val PRAYER_TIMES_JSON = stringPreferencesKey("kmp_prayer_times_json")
        val PRAYER_LOGS_JSON = stringPreferencesKey("kmp_prayer_logs_json")
        val CITY_ID = stringPreferencesKey("kmp_city_id")
        val CALC_METHOD = intPreferencesKey("kmp_calc_method")
        val HIJRI_OFFSET = intPreferencesKey("kmp_hijri_offset")
        val APP_LANGUAGE = stringPreferencesKey("kmp_app_language")
        val HAPTICS_ENABLED = booleanPreferencesKey("kmp_haptics_enabled")
        val SPEAK_ON_TAP = booleanPreferencesKey("kmp_speak_on_tap")
    }

    val snapshotFlow: Flow<SharedAppSnapshot> = dataStore.data.map { prefs ->
        val adhkar = prefs[Keys.ADHKAR_JSON]?.let { raw ->
            runCatching { json.decodeFromString<List<SharedDhikr>>(raw) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: SharedBuiltInAdhkar.defaults()

        val reminders = prefs[Keys.REMINDERS_JSON]?.let { raw ->
            runCatching { json.decodeFromString<List<SharedDhikrReminder>>(raw) }.getOrNull()
        }.orEmpty()

        val cachedPrayer = prefs[Keys.PRAYER_TIMES_JSON]?.let { raw ->
            runCatching { json.decodeFromString<SharedPrayerTimes>(raw) }.getOrNull()
        }

        val logs = prefs[Keys.PRAYER_LOGS_JSON]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
        }.orEmpty()

        SharedAppSnapshot(
            mainCount = prefs[Keys.MAIN_COUNT] ?: 0,
            dailyGoal = (prefs[Keys.DAILY_GOAL] ?: 33).coerceIn(1, 999),
            todayTotal = prefs[Keys.TODAY_TOTAL] ?: 0,
            activeDhikrId = prefs[Keys.ACTIVE_DHIKR_ID] ?: -1L,
            adhkar = adhkar,
            reminders = reminders,
            cachedPrayerTimes = cachedPrayer,
            prayerLogs = logs,
            selectedCityId = prefs[Keys.CITY_ID] ?: "makkah",
            calculationMethod = SharedCalculationMethod.fromApiId(prefs[Keys.CALC_METHOD] ?: 0),
            hijriOffset = SharedHijriConverter.clampOffset(prefs[Keys.HIJRI_OFFSET] ?: 0),
            appLanguage = SharedAppLanguage.fromTag(prefs[Keys.APP_LANGUAGE]),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            speakOnTap = prefs[Keys.SPEAK_ON_TAP] ?: true
        )
    }

    suspend fun incrementCounter() {
        dataStore.edit { prefs ->
            val activeId = prefs[Keys.ACTIVE_DHIKR_ID] ?: -1L
            prefs[Keys.TODAY_TOTAL] = (prefs[Keys.TODAY_TOTAL] ?: 0) + 1
            if (activeId > 0L) {
                val list = decodeAdhkar(prefs[Keys.ADHKAR_JSON]).map { item ->
                    if (item.id == activeId) item.copy(currentCount = item.currentCount + 1) else item
                }
                prefs[Keys.ADHKAR_JSON] = json.encodeToString(list)
            } else {
                prefs[Keys.MAIN_COUNT] = (prefs[Keys.MAIN_COUNT] ?: 0) + 1
            }
        }
    }

    suspend fun resetCounter() {
        dataStore.edit { prefs ->
            val activeId = prefs[Keys.ACTIVE_DHIKR_ID] ?: -1L
            if (activeId > 0L) {
                val list = decodeAdhkar(prefs[Keys.ADHKAR_JSON]).map { item ->
                    if (item.id == activeId) item.copy(currentCount = 0) else item
                }
                prefs[Keys.ADHKAR_JSON] = json.encodeToString(list)
            } else {
                prefs[Keys.MAIN_COUNT] = 0
            }
        }
    }

    suspend fun setDailyGoal(goal: Int) {
        val clamped = goal.coerceIn(1, 999)
        dataStore.edit { prefs ->
            val activeId = prefs[Keys.ACTIVE_DHIKR_ID] ?: -1L
            if (activeId > 0L) {
                val list = decodeAdhkar(prefs[Keys.ADHKAR_JSON]).map { item ->
                    if (item.id == activeId) item.copy(targetCount = clamped) else item
                }
                prefs[Keys.ADHKAR_JSON] = json.encodeToString(list)
            } else {
                prefs[Keys.DAILY_GOAL] = clamped
            }
        }
    }

    suspend fun setActiveDhikr(id: Long) {
        dataStore.edit { it[Keys.ACTIVE_DHIKR_ID] = id }
    }

    suspend fun addDhikr(text: String, target: Int, category: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dataStore.edit { prefs ->
            val list = decodeAdhkar(prefs[Keys.ADHKAR_JSON]).toMutableList()
            val nextId = (list.maxOfOrNull { it.id } ?: 10L) + 1L
            list.add(0, SharedDhikr(nextId, clean, target.coerceIn(1, 999), 0, category, false))
            prefs[Keys.ADHKAR_JSON] = json.encodeToString(list)
        }
    }

    suspend fun deleteDhikr(id: Long) {
        dataStore.edit { prefs ->
            val list = decodeAdhkar(prefs[Keys.ADHKAR_JSON]).filterNot { it.id == id }
            prefs[Keys.ADHKAR_JSON] = json.encodeToString(list)
            if (prefs[Keys.ACTIVE_DHIKR_ID] == id) {
                prefs[Keys.ACTIVE_DHIKR_ID] = -1L
            }
        }
    }

    suspend fun savePrayerTimes(times: SharedPrayerTimes) {
        dataStore.edit { it[Keys.PRAYER_TIMES_JSON] = json.encodeToString(times) }
    }

    suspend fun setPrayerLog(dateIso: String, prayer: SharedPrayerName, status: SharedPrayerTrackingStatus) {
        dataStore.edit { prefs ->
            val map = prefs[Keys.PRAYER_LOGS_JSON]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            map["$dateIso|${prayer.key}"] = status.key
            prefs[Keys.PRAYER_LOGS_JSON] = json.encodeToString(map)
        }
    }

    suspend fun saveReminder(reminder: SharedDhikrReminder): SharedDhikrReminder {
        var saved = reminder
        dataStore.edit { prefs ->
            val list = prefs[Keys.REMINDERS_JSON]?.let { raw ->
                runCatching { json.decodeFromString<List<SharedDhikrReminder>>(raw) }.getOrNull()
            }?.toMutableList() ?: mutableListOf()
            if (reminder.id <= 0L) {
                val nextId = (list.maxOfOrNull { it.id } ?: 0L) + 1L
                saved = reminder.copy(id = nextId)
                list.add(0, saved)
            } else {
                val idx = list.indexOfFirst { it.id == reminder.id }
                if (idx >= 0) list[idx] = reminder else list.add(0, reminder)
            }
            prefs[Keys.REMINDERS_JSON] = json.encodeToString(list)
        }
        return saved
    }

    suspend fun deleteReminder(id: Long) {
        dataStore.edit { prefs ->
            val list = prefs[Keys.REMINDERS_JSON]?.let { raw ->
                runCatching { json.decodeFromString<List<SharedDhikrReminder>>(raw) }.getOrNull()
            }.orEmpty().filterNot { it.id == id }
            prefs[Keys.REMINDERS_JSON] = json.encodeToString(list)
        }
    }

    suspend fun setSelectedCity(cityId: String) {
        dataStore.edit { it[Keys.CITY_ID] = cityId }
    }

    suspend fun setCalculationMethod(method: SharedCalculationMethod) {
        dataStore.edit { it[Keys.CALC_METHOD] = method.apiId }
    }

    suspend fun setHijriOffset(offset: Int) {
        dataStore.edit { it[Keys.HIJRI_OFFSET] = SharedHijriConverter.clampOffset(offset) }
    }

    suspend fun setAppLanguage(lang: SharedAppLanguage) {
        dataStore.edit { it[Keys.APP_LANGUAGE] = lang.tag }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setSpeakOnTap(enabled: Boolean) {
        dataStore.edit { it[Keys.SPEAK_ON_TAP] = enabled }
    }

    private fun decodeAdhkar(raw: String?): List<SharedDhikr> =
        raw?.let { runCatching { json.decodeFromString<List<SharedDhikr>>(it) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: SharedBuiltInAdhkar.defaults()
}
