package com.islamic.tasbih.ui.screens.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.repository.DhikrRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.AdhanSoundOption
import com.islamic.tasbih.domain.model.AppLanguage
import com.islamic.tasbih.domain.model.CalculationMethodOption
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.UserSettings
import com.islamic.tasbih.domain.usecase.GetPrayerTimesUseCase
import com.islamic.tasbih.domain.util.QuranWirdCalculator
import com.islamic.tasbih.notification.PrayerAlarmReceiver
import com.islamic.tasbih.notification.PrayerAlarmScheduler
import com.islamic.tasbih.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val canScheduleExactAlarms: Boolean = true,
    val systemTalkBackActive: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val dhikrRepository: DhikrRepository,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val getPrayerTimesUseCase: GetPrayerTimesUseCase,
    private val widgetUpdater: WidgetUpdater
) : ViewModel() {

    private val exactAlarmGranted = MutableStateFlow(alarmScheduler.canScheduleExactAlarms())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        exactAlarmGranted,
        settingsRepository.systemTalkBackActive
    ) { settings, canExact, talkBackActive ->
        SettingsUiState(
            settings = settings,
            canScheduleExactAlarms = canExact,
            systemTalkBackActive = talkBackActive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms(),
            systemTalkBackActive = settingsRepository.isSystemTalkBackCurrentlyActive()
        )
    )

    fun refreshSystemStates() {
        exactAlarmGranted.value = alarmScheduler.canScheduleExactAlarms()
        settingsRepository.refreshSystemAccessibilityState()
        viewModelScope.launch {
            alarmScheduler.scheduleAllFromCache()
        }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHapticEnabled(enabled)
        }
    }

    fun setAccessibilityMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAccessibilityMode(enabled)
        }
    }

    fun setDhikrSpeakOnTap(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDhikrSpeakOnTap(enabled)
        }
    }

    fun setShowWelcome(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowWelcome(show)
        }
    }

    fun setSoundClickEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundClickEnabled(enabled)
        }
    }

    fun setAdhanMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAdhanMasterEnabled(enabled)
            alarmScheduler.scheduleAllFromCache()
        }
    }

    fun setAdhanSoundOption(option: AdhanSoundOption) {
        viewModelScope.launch {
            settingsRepository.setAdhanSoundOption(option)
        }
    }

    fun setPrayerTrackingReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrayerTrackingReminderEnabled(enabled)
            alarmScheduler.scheduleAllFromCache()
        }
    }

    fun setQuranWirdEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setQuranWirdEnabled(enabled)
            alarmScheduler.scheduleAllFromCache()
            widgetUpdater.updatePrayer()
        }
    }

    fun setQuranWirdTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setQuranWirdTime(hour, minute)
            alarmScheduler.scheduleAllFromCache()
        }
    }

    fun setQuranWirdAyahCount(count: Int) {
        viewModelScope.launch {
            settingsRepository.setQuranWirdAyahCount(count)
            widgetUpdater.updatePrayer()
        }
    }

    fun triggerTestQuranWirdNow(context: android.content.Context) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            PrayerAlarmReceiver.postQuranWirdNotification(
                context = context.applicationContext,
                isTest = true
            )
        }
    }

    fun setPrayerAlertEnabled(prayer: PrayerName, enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrayerAlertEnabled(prayer, enabled)
            alarmScheduler.scheduleAllFromCache()
        }
    }

    fun setCalculationMethod(method: CalculationMethodOption) {
        viewModelScope.launch {
            settingsRepository.setCalculationMethod(method)
            getPrayerTimesUseCase.refresh(force = true)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setAppLanguage(language)
            val locales = when (language) {
                AppLanguage.ARABIC -> LocaleListCompat.forLanguageTags("ar")
                AppLanguage.ENGLISH -> LocaleListCompat.forLanguageTags("en")
                AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
            }
            AppCompatDelegate.setApplicationLocales(locales)
            alarmScheduler.scheduleAllFromCache()
            widgetUpdater.updateAll()
        }
    }

    fun restoreDefaultAdhkar() {
        viewModelScope.launch {
            dhikrRepository.restoreMissingBuiltInDefaults()
        }
    }

    fun scheduleTestNotificationInTwoMinutes() {
        alarmScheduler.scheduleTestNotification(delaySeconds = 120)
    }
}
