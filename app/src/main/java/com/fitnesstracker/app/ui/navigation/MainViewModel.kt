package com.fitnesstracker.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.StrengthRepository
import com.fitnesstracker.app.domain.model.UserSettings
import com.fitnesstracker.app.domain.model.WorkoutSession
import com.fitnesstracker.app.service.GpsTrackingService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsStore: SettingsStore,
    strengthRepository: StrengthRepository,
) : ViewModel() {

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsStore.settings
        .onEach { _settingsLoaded.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserSettings(),
        )

    val activeWorkout: StateFlow<WorkoutSession?> = strengthRepository.observeActiveSession()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null,
        )

    val gpsState = GpsTrackingService.trackingState
}
