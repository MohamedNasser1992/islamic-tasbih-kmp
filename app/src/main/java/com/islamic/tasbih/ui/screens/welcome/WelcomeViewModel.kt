package com.islamic.tasbih.ui.screens.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    fun completeWelcome(dontShowAgain: Boolean, onCompleted: () -> Unit) {
        viewModelScope.launch {
            if (dontShowAgain) {
                settingsRepository.setWelcomeShownPermanently(true)
            }
            onCompleted()
        }
    }
}
