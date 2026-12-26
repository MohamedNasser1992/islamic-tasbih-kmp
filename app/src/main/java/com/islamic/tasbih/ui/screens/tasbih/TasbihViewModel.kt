package com.islamic.tasbih.ui.screens.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.local.entity.Dhikr
import com.islamic.tasbih.data.repository.DhikrRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.data.repository.TasbihRepository
import com.islamic.tasbih.domain.util.DhikrSpeechError
import com.islamic.tasbih.domain.util.DhikrSpeechManager
import com.islamic.tasbih.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TasbihUiState(
    val activeDhikr: Dhikr? = null,
    val currentCount: Int = 0,
    val targetCount: Int = 33,
    val todayTotal: Int = 0,
    val soundEnabled: Boolean = false,
    val hapticEnabled: Boolean = true,
    val accessibilityMode: Boolean = false,
    val adhkarList: List<Dhikr> = emptyList(),
    val isSpeakingActiveDhikr: Boolean = false
)

@HiltViewModel
class TasbihViewModel @Inject constructor(
    private val tasbihRepository: TasbihRepository,
    private val dhikrRepository: DhikrRepository,
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: WidgetUpdater,
    private val speechManager: DhikrSpeechManager
) : ViewModel() {

    private val _goalReachedEvents = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val goalReachedEvents: SharedFlow<Int> = _goalReachedEvents.asSharedFlow()
    val speechErrorEvents: SharedFlow<DhikrSpeechError> = speechManager.errorEvents

    init {
        viewModelScope.launch {
            dhikrRepository.ensureBuiltInSeeded()
        }
    }

    val uiState: StateFlow<TasbihUiState> = combine(
        tasbihRepository.observeState(),
        settingsRepository.settingsFlow,
        dhikrRepository.observeAll(),
        speechManager.speakingDhikrId
    ) { tasbihState, settings, adhkar, speakingId ->
        val active = adhkar.firstOrNull { it.id == settings.activeDhikrId }
        val count = active?.currentCount ?: tasbihState.currentCount
        val target = active?.targetCount ?: tasbihState.dailyGoal

        TasbihUiState(
            activeDhikr = active,
            currentCount = count,
            targetCount = target,
            todayTotal = tasbihState.todayTotal,
            soundEnabled = settings.soundClickEnabled,
            hapticEnabled = settings.hapticEnabled,
            accessibilityMode = settings.accessibilityMode,
            adhkarList = adhkar,
            isSpeakingActiveDhikr = active != null && speakingId == active.id
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasbihUiState()
    )

    fun toggleSpeakActiveDhikr() {
        val active = uiState.value.activeDhikr ?: return
        speechManager.toggleSpeak(active.id, active.text)
    }

    fun stopSpeaking() {
        speechManager.stop()
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.stop()
    }

    fun increment() {
        val current = uiState.value
        val active = current.activeDhikr
        val nextCount = current.currentCount + 1
        val target = current.targetCount

        viewModelScope.launch {
            if (active != null) {
                dhikrRepository.incrementCount(active.id)
                tasbihRepository.recordTodayTotalOnly()
            } else {
                tasbihRepository.incrementMainCounter()
            }
            if (nextCount == target) {
                _goalReachedEvents.tryEmit(target)
            }
            widgetUpdater.updateTasbih()
        }
    }

    fun resetCounter() {
        val active = uiState.value.activeDhikr
        viewModelScope.launch {
            if (active != null) {
                dhikrRepository.resetCount(active.id)
            } else {
                tasbihRepository.resetMainCounter()
            }
            widgetUpdater.updateTasbih()
        }
    }

    fun updateGoal(newGoal: Int) {
        val active = uiState.value.activeDhikr
        viewModelScope.launch {
            if (active != null) {
                dhikrRepository.updateDhikr(active.copy(targetCount = newGoal.coerceIn(1, 999)))
            } else {
                tasbihRepository.updateDailyGoal(newGoal)
            }
            widgetUpdater.updateTasbih()
        }
    }

    fun selectActiveDhikr(dhikrId: Long?) {
        viewModelScope.launch {
            settingsRepository.setActiveDhikrId(dhikrId ?: -1L)
            widgetUpdater.updateTasbih()
        }
    }

    fun toggleSoundClick() {
        val next = !uiState.value.soundEnabled
        viewModelScope.launch {
            settingsRepository.setSoundClickEnabled(next)
        }
    }
}

