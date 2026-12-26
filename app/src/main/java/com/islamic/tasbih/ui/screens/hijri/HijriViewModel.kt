package com.islamic.tasbih.ui.screens.hijri

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.HijriDateInfo
import com.islamic.tasbih.domain.usecase.GetHijriDateUseCase
import com.islamic.tasbih.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HijriViewModel @Inject constructor(
    getHijriDateUseCase: GetHijriDateUseCase,
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: WidgetUpdater
) : ViewModel() {

    val hijriState: StateFlow<HijriDateInfo> = getHijriDateUseCase.observeCurrentHijriDate()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = getHijriDateUseCase.getForDate(LocalDate.now(), 0)
        )

    fun setDayOffset(offset: Int) {
        viewModelScope.launch {
            settingsRepository.setHijriOffset(offset)
            widgetUpdater.updatePrayer()
        }
    }
}

