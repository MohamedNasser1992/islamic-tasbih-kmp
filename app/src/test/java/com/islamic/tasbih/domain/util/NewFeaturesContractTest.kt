package com.islamic.tasbih.domain.util

import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.AdhanSoundOption
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.QuranScriptMode
import com.islamic.tasbih.domain.model.QuranThemeMode
import com.islamic.tasbih.domain.model.QuranViewMode
import com.islamic.tasbih.domain.model.UserSettings
import com.islamic.tasbih.ui.navigation.TasbihDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewFeaturesContractTest {

    @Test
    fun `UserSettings defaults enable haptics and welcome screen while keeping existing defaults`() {
        val defaults = UserSettings()
        assertTrue(defaults.hapticEnabled)
        assertTrue(defaults.showWelcome)
        assertFalse(defaults.soundClickEnabled)
        assertFalse(defaults.accessibilityMode)
        assertTrue(defaults.prayerTrackingReminderEnabled)
        assertEquals(AdhanSoundOption.ADHAN_VOICE, defaults.adhanSoundOption)
        assertEquals(QuranViewMode.MUSHAF_PAGE, defaults.quranViewMode)
        assertEquals(QuranThemeMode.CLASSIC_MUSHAF, defaults.quranTheme)
        assertEquals(QuranScriptMode.UTHMANI, defaults.quranScriptMode)
        assertEquals(1, defaults.quranLastPage)
        assertEquals(-1L, defaults.activeDhikrId)
        assertEquals(0, defaults.hijriDayOffset)
    }

    @Test
    fun `DataStore keys preserve legacy keys and expose required new keys`() {
        assertEquals("haptic_enabled", SettingsRepository.Keys.HAPTIC_ENABLED.name)
        assertEquals("haptics_enabled", SettingsRepository.Keys.HAPTICS_ENABLED.name)
        assertEquals("welcome_shown_permanently", SettingsRepository.Keys.WELCOME_SHOWN.name)
        assertEquals("accessibility_mode", SettingsRepository.Keys.ACCESSIBILITY_MODE.name)
        assertEquals("hijri_day_offset", SettingsRepository.Keys.HIJRI_OFFSET.name)
        assertEquals("adhan_sound_option", SettingsRepository.Keys.ADHAN_SOUND_OPTION.name)
        assertEquals(
            "prayer_tracking_reminder_enabled",
            SettingsRepository.Keys.PRAYER_TRACKING_REMINDER_ENABLED.name
        )
        assertEquals("quran_view_mode", SettingsRepository.Keys.QURAN_VIEW_MODE.name)
        assertEquals("quran_theme", SettingsRepository.Keys.QURAN_THEME.name)
        assertEquals("quran_script_mode", SettingsRepository.Keys.QURAN_SCRIPT_MODE.name)
    }

    @Test
    fun `TasbihDestination bottomTabs and Adhan v2 channels and sound options stay consistent`() {
        assertEquals("tasbih", TasbihDestination.Tasbih.route)
        val tabs = TasbihDestination.bottomTabs
        assertEquals(5, tabs.size)
        tabs.forEach { tab ->
            assertNotNull(tab)
            assertTrue(tab.route.isNotBlank())
        }
        assertTrue(tabs.contains(TasbihDestination.Quran))
        assertTrue(tabs.contains(TasbihDestination.More))

        val adhanCodes = PrayerName.obligatoryPrayers.map { it.requestCode }.toSet()
        val reminderCodes = PrayerName.obligatoryPrayers.map { it.trackingReminderRequestCode }.toSet()
        assertEquals(5, adhanCodes.size)
        assertEquals(5, reminderCodes.size)
        assertTrue(adhanCodes.intersect(reminderCodes).isEmpty())

        val v2Channels = PrayerName.obligatoryPrayers.map { it.channelId }.toSet()
        assertEquals(5, v2Channels.size)
        assertTrue(v2Channels.all { it.endsWith("_v2") })

        assertEquals(AdhanSoundOption.SHORT_CHIME, AdhanSoundOption.fromKey("short_chime"))
        assertEquals(AdhanSoundOption.ADHAN_VOICE, AdhanSoundOption.fromKey("adhan_voice"))
        assertEquals(AdhanSoundOption.ADHAN_VOICE, AdhanSoundOption.fromKey(null))
        assertEquals(AdhanSoundOption.ADHAN_VOICE, AdhanSoundOption.fromKey("unknown"))
    }
}
