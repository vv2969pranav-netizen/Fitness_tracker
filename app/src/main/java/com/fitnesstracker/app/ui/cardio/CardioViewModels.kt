package com.fitnesstracker.app.ui.cardio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.CardioRepository
import com.fitnesstracker.app.domain.model.CardioActivityType
import com.fitnesstracker.app.domain.model.CardioSession
import com.fitnesstracker.app.domain.model.CardioSessionDetail
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.service.GpsTrackingService
import com.fitnesstracker.app.service.GpsTrackingState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CardioViewModel @Inject constructor(
    private val cardioRepository: CardioRepository,
    settingsStore: SettingsStore
) : ViewModel() {

    val sessions: StateFlow<List<CardioSession>> = cardioRepository.observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val unitSystem: StateFlow<UnitSystem> = settingsStore.settings
        .map { it.unitSystem }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UnitSystem.METRIC)

    val trackingState: StateFlow<GpsTrackingState> = GpsTrackingService.trackingState

    private val _selectedActivityType = MutableStateFlow(CardioActivityType.RUN)
    val selectedActivityType: StateFlow<CardioActivityType> = _selectedActivityType.asStateFlow()

    fun selectActivityType(type: CardioActivityType) {
        _selectedActivityType.value = type
    }

    fun logManualSession(
        activityType: CardioActivityType,
        distanceMeters: Double,
        durationMs: Long,
        notes: String,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = cardioRepository.logManualCardio(
                activityType = activityType,
                startedAt = System.currentTimeMillis(),
                durationMs = durationMs,
                distanceMeters = distanceMeters,
                notes = notes
            )
            onSaved(id)
        }
    }
}

@HiltViewModel
class ActiveRunViewModel @Inject constructor(
    settingsStore: SettingsStore
) : ViewModel() {
    val trackingState: StateFlow<GpsTrackingState> = GpsTrackingService.trackingState
    val lastSavedSessionId: StateFlow<Long?> = GpsTrackingService.lastSavedSessionId
    val isSaving: StateFlow<Boolean> = GpsTrackingService.isSaving

    val unitSystem: StateFlow<UnitSystem> = settingsStore.settings
        .map { it.unitSystem }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UnitSystem.METRIC)

    fun clearLastSavedSessionId() {
        GpsTrackingService.clearLastSavedSessionId()
    }
}

@HiltViewModel
class CardioDetailViewModel @Inject constructor(
    private val cardioRepository: CardioRepository,
    settingsStore: SettingsStore,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _sessionId = MutableStateFlow(savedStateHandle.get<Long>("sessionId") ?: 0L)

    val unitSystem: StateFlow<UnitSystem> = settingsStore.settings
        .map { it.unitSystem }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UnitSystem.METRIC)

    private val _detail = MutableStateFlow<CardioSessionDetail?>(null)
    val detail: StateFlow<CardioSessionDetail?> = _detail.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private var boundSessionId: Long = -1L
    private var detailJob: kotlinx.coroutines.Job? = null

    fun bindSession(sessionId: Long) {
        if (boundSessionId == sessionId) return
        boundSessionId = sessionId
        _sessionId.value = sessionId
        _isLoaded.value = false
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            cardioRepository.observeSessionDetail(sessionId).collect { loaded ->
                _detail.value = loaded
                _isLoaded.value = true
            }
        }
    }

    fun deleteSession(onDeleted: () -> Unit) {
        val id = _sessionId.value
        if (id <= 0L) return
        viewModelScope.launch {
            cardioRepository.deleteSession(id)
            onDeleted()
        }
    }
}
