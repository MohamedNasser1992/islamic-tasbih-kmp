package com.islamic.tasbih.ui.screens.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.local.entity.Dhikr
import com.islamic.tasbih.data.repository.DhikrRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.AdhkarCategory
import com.islamic.tasbih.domain.util.DhikrSpeechError
import com.islamic.tasbih.domain.util.DhikrSpeechManager
import com.islamic.tasbih.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdhkarUiState(
    val selectedCategory: AdhkarCategory = AdhkarCategory.ALL,
    val items: List<Dhikr> = emptyList(),
    val activeDhikrId: Long = -1L,
    val hapticEnabled: Boolean = true,
    val accessibilityMode: Boolean = false,
    val speakOnTap: Boolean = true,
    val speakingDhikrId: Long? = null
)

@HiltViewModel
class AdhkarViewModel @Inject constructor(
    private val dhikrRepository: DhikrRepository,
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: WidgetUpdater,
    private val speechManager: DhikrSpeechManager
) : ViewModel() {

    private val selectedCategory = MutableStateFlow(AdhkarCategory.ALL)
    val speechErrorEvents: SharedFlow<DhikrSpeechError> = speechManager.errorEvents

    init {
        viewModelScope.launch {
            dhikrRepository.ensureBuiltInSeeded()
        }
    }

    val uiState: StateFlow<AdhkarUiState> = combine(
        dhikrRepository.observeAll(),
        settingsRepository.settingsFlow,
        selectedCategory,
        speechManager.speakingDhikrId
    ) { allItems, settings, category, speakingId ->
        val filtered = if (category == AdhkarCategory.ALL) {
            allItems
        } else {
            allItems.filter { it.category.equals(category.key, ignoreCase = true) }
        }
        AdhkarUiState(
            selectedCategory = category,
            items = filtered,
            activeDhikrId = settings.activeDhikrId,
            hapticEnabled = settings.hapticEnabled,
            accessibilityMode = settings.accessibilityMode,
            speakOnTap = settings.dhikrSpeakOnTap,
            speakingDhikrId = speakingId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AdhkarUiState()
    )

    fun toggleSpeakDhikr(dhikr: Dhikr) {
        speechManager.toggleSpeak(dhikr.id, dhikr.text)
    }

    fun stopSpeaking() {
        speechManager.stop()
    }

    fun setSpeakOnTap(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDhikrSpeakOnTap(enabled)
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.stop()
    }

    fun selectCategory(category: AdhkarCategory) {
        selectedCategory.value = category
    }

    fun selectActiveDhikr(id: Long) {
        viewModelScope.launch {
            settingsRepository.setActiveDhikrId(id)
            widgetUpdater.updateTasbih()
        }
    }

    fun addDhikr(text: String, targetCount: Int, category: AdhkarCategory) {
        viewModelScope.launch {
            dhikrRepository.addDhikr(
                text = text,
                targetCount = targetCount,
                category = category.key
            )
        }
    }

    fun updateDhikr(dhikr: Dhikr, newText: String, newTarget: Int, newCategory: AdhkarCategory) {
        viewModelScope.launch {
            dhikrRepository.updateDhikr(
                dhikr.copy(
                    text = newText,
                    targetCount = newTarget,
                    category = newCategory.key
                )
            )
            widgetUpdater.updateTasbih()
        }
    }

    fun deleteDhikr(dhikr: Dhikr) {
        viewModelScope.launch {
            if (uiState.value.activeDhikrId == dhikr.id) {
                settingsRepository.setActiveDhikrId(-1L)
            }
            dhikrRepository.deleteById(dhikr.id)
            widgetUpdater.updateTasbih()
        }
    }

    fun restoreDeletedDhikr(dhikr: Dhikr) {
        viewModelScope.launch {
            dhikrRepository.restoreDeletedDhikr(dhikr)
        }
    }

    fun resetDhikrProgress(id: Long) {
        viewModelScope.launch {
            dhikrRepository.resetCount(id)
            widgetUpdater.updateTasbih()
        }
    }
}

