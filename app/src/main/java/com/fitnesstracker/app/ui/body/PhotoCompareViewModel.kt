package com.fitnesstracker.app.ui.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.BodyRepository
import com.fitnesstracker.app.domain.model.ProgressPhoto
import com.fitnesstracker.app.domain.model.UnitSystem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class PhotoCompareUiState(
    val isLoading: Boolean = true,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val leftPhoto: ProgressPhoto? = null,
    val rightPhoto: ProgressPhoto? = null,
    val isSwapped: Boolean = false,
    val errorMessage: String? = null,
) {
    val displayedLeft: ProgressPhoto?
        get() = if (isSwapped) rightPhoto else leftPhoto

    val displayedRight: ProgressPhoto?
        get() = if (isSwapped) leftPhoto else rightPhoto
}

private data class ComparePhotoPair(
    val isLoading: Boolean = true,
    val leftPhoto: ProgressPhoto? = null,
    val rightPhoto: ProgressPhoto? = null,
    val isSwapped: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class PhotoCompareViewModel @Inject constructor(
    private val bodyRepository: BodyRepository,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val pairState = MutableStateFlow(ComparePhotoPair())

    val uiState: StateFlow<PhotoCompareUiState> = combine(
        pairState,
        settingsStore.settings,
    ) { pair, settings ->
        PhotoCompareUiState(
            isLoading = pair.isLoading,
            unitSystem = settings.unitSystem,
            leftPhoto = pair.leftPhoto,
            rightPhoto = pair.rightPhoto,
            isSwapped = pair.isSwapped,
            errorMessage = pair.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PhotoCompareUiState(isLoading = true),
    )

    fun loadPhotos(leftPhotoId: Long, rightPhotoId: Long) {
        viewModelScope.launch {
            pairState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val left = bodyRepository.getPhotoById(leftPhotoId)
                val right = bodyRepository.getPhotoById(rightPhotoId)
                pairState.update {
                    it.copy(
                        isLoading = false,
                        leftPhoto = left,
                        rightPhoto = right,
                        isSwapped = false,
                    )
                }
            } catch (e: Exception) {
                pairState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Could not load photos",
                    )
                }
            }
        }
    }

    fun swap() {
        pairState.update { it.copy(isSwapped = !it.isSwapped) }
    }

    fun resolvePhotoFile(relativePath: String): File? = bodyRepository.resolvePhotoFile(relativePath)
}
