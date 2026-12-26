package com.islamic.tasbih.ui.screens.reminders

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.local.entity.Dhikr
import com.islamic.tasbih.data.local.entity.DhikrReminder
import com.islamic.tasbih.data.repository.DhikrReminderRepository
import com.islamic.tasbih.data.repository.DhikrRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.AppLanguage
import com.islamic.tasbih.domain.util.DhikrReminderCalculator
import com.islamic.tasbih.notification.PrayerAlarmReceiver
import com.islamic.tasbih.notification.PrayerAlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DhikrRemindersUiState(
    val reminders: List<DhikrReminder> = emptyList(),
    val availableAdhkar: List<Dhikr> = emptyList(),
    val hapticEnabled: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.ARABIC
)

@HiltViewModel
class DhikrRemindersViewModel @Inject constructor(
    private val reminderRepository: DhikrReminderRepository,
    private val dhikrRepository: DhikrRepository,
    private val settingsRepository: SettingsRepository,
    private val alarmScheduler: PrayerAlarmScheduler
) : ViewModel() {

    init {
        viewModelScope.launch {
            dhikrRepository.ensureBuiltInSeeded()
        }
    }

    val uiState: StateFlow<DhikrRemindersUiState> = combine(
        reminderRepository.observeAll(),
        dhikrRepository.observeAll(),
        settingsRepository.settingsFlow
    ) { reminders, adhkar, settings ->
        DhikrRemindersUiState(
            reminders = reminders,
            availableAdhkar = adhkar,
            hapticEnabled = settings.hapticEnabled,
            appLanguage = settings.appLanguage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DhikrRemindersUiState()
    )

    fun saveReminder(
        existing: DhikrReminder?,
        title: String,
        dhikrText: String,
        startHour: Int,
        startMinute: Int,
        repeatCountPerDay: Int,
        intervalMinutes: Int,
        daysOfWeekMask: Int,
        soundMode: String,
        customSoundUri: String?,
        customSoundTitle: String?
    ) {
        val cleanText = dhikrText.trim()
        if (cleanText.isEmpty() || daysOfWeekMask == 0) return

        val safeRepeats = repeatCountPerDay.coerceIn(
            DhikrReminderCalculator.MIN_REPEATS_PER_DAY,
            DhikrReminderCalculator.MAX_REPEATS_PER_DAY
        )
        val safeInterval = intervalMinutes.coerceIn(15, 720)
        val resolvedSoundMode = if (
            soundMode == DhikrReminder.SOUND_CUSTOM_URI && customSoundUri.isNullOrBlank()
        ) {
            DhikrReminder.SOUND_SYSTEM_DEFAULT
        } else {
            soundMode
        }

        viewModelScope.launch {
            val saved = if (existing == null) {
                val draft = DhikrReminder(
                    title = title.trim(),
                    dhikrText = cleanText,
                    startHour = startHour.coerceIn(0, 23),
                    startMinute = startMinute.coerceIn(0, 59),
                    repeatCountPerDay = safeRepeats,
                    intervalMinutes = safeInterval,
                    daysOfWeekMask = daysOfWeekMask,
                    isEnabled = true,
                    soundMode = resolvedSoundMode,
                    customSoundUri = customSoundUri?.takeIf { it.isNotBlank() },
                    customSoundTitle = customSoundTitle?.takeIf { it.isNotBlank() }
                )
                val newId = reminderRepository.insert(draft)
                draft.copy(id = newId)
            } else {
                val updated = existing.copy(
                    title = title.trim(),
                    dhikrText = cleanText,
                    startHour = startHour.coerceIn(0, 23),
                    startMinute = startMinute.coerceIn(0, 59),
                    repeatCountPerDay = safeRepeats,
                    intervalMinutes = safeInterval,
                    daysOfWeekMask = daysOfWeekMask,
                    soundMode = resolvedSoundMode,
                    customSoundUri = customSoundUri?.takeIf { it.isNotBlank() },
                    customSoundTitle = customSoundTitle?.takeIf { it.isNotBlank() }
                )
                reminderRepository.update(updated)
                updated
            }

            if (saved.isEnabled) {
                alarmScheduler.scheduleDhikrReminder(saved)
            } else {
                alarmScheduler.cancelDhikrReminder(saved.id)
            }
        }
    }

    fun toggleEnabled(reminder: DhikrReminder, enabled: Boolean) {
        viewModelScope.launch {
            reminderRepository.setEnabled(reminder.id, enabled)
            val updated = reminder.copy(isEnabled = enabled)
            if (enabled) {
                alarmScheduler.scheduleDhikrReminder(updated)
            } else {
                alarmScheduler.cancelDhikrReminder(reminder.id)
            }
        }
    }

    fun deleteReminder(reminder: DhikrReminder) {
        viewModelScope.launch {
            alarmScheduler.cancelDhikrReminder(reminder.id)
            reminderRepository.deleteById(reminder.id)
        }
    }

    fun testReminderNow(context: Context, reminder: DhikrReminder) {
        PrayerAlarmReceiver.postDhikrReminderNotification(
            context = context,
            reminderId = reminder.id,
            title = reminder.title,
            dhikrText = reminder.dhikrText,
            soundMode = reminder.soundMode,
            customSoundUri = reminder.customSoundUri,
            customSoundTitle = reminder.customSoundTitle,
            appLanguage = uiState.value.appLanguage
        )
    }
}
