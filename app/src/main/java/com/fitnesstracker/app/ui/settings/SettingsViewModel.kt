package com.fitnesstracker.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.domain.model.AppTab
import com.fitnesstracker.app.domain.model.ThemeMode
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val errorMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = settingsStore.settings
        .map { SettingsUiState(isLoading = false, settings = it) }
        .catch { throwable ->
            emit(
                SettingsUiState(
                    isLoading = false,
                    errorMessage = throwable.message ?: "Failed to load settings",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SettingsUiState(isLoading = true),
        )

    fun setStartTab(tab: AppTab) {
        viewModelScope.launch {
            settingsStore.setStartTab(tab)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsStore.setThemeMode(mode)
        }
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch {
            settingsStore.setUnitSystem(unitSystem)
        }
    }

    fun setDefaultRestSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsStore.setDefaultRestSeconds(
                seconds.coerceIn(SettingsStore.MIN_REST_SECONDS, SettingsStore.MAX_REST_SECONDS),
            )
        }
    }

    fun adjustRestSeconds(delta: Int) {
        val current = uiState.value.settings.defaultRestSeconds
        setDefaultRestSeconds(current + delta)
    }
}
