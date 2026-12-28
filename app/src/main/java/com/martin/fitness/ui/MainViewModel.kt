package com.martin.fitness.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val themePreferences: ThemePreferences
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val themeSettings: StateFlow<ThemeSettings> = themePreferences.themeSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ThemeSettings()
        )

    val activeWeek: StateFlow<Int> = repository.observeActiveMesocycle()
        .map { it?.activeWeek ?: 1 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = 1
        )

    fun setUiStyle(uiStyle: UiStyle) {
        viewModelScope.launch { themePreferences.setUiStyle(uiStyle) }
    }

    fun setDarkMode(darkMode: DarkMode) {
        viewModelScope.launch { themePreferences.setDarkMode(darkMode) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setAmoledBlack(enabled) }
    }
}
