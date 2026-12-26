package com.islamic.tasbih.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface AppLaunchState {
    data object Loading : AppLaunchState
    data class Ready(
        val showWelcome: Boolean,
        val accessibilityMode: Boolean
    ) : AppLaunchState
}

@HiltViewModel
class AppLaunchViewModel @Inject constructor(
    settingsRepository: SettingsRepository
) : ViewModel() {

    val launchState: StateFlow<AppLaunchState> = combine(
        settingsRepository.showWelcome,
        settingsRepository.accessibilityMode
    ) { showWelcome, accessibilityMode ->
        AppLaunchState.Ready(
            showWelcome = showWelcome,
            accessibilityMode = accessibilityMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppLaunchState.Loading
    )
}
