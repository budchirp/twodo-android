package dev.cankolay.twodo.android.presentation.viewmodel.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.model.application.SettingsState
import dev.cankolay.twodo.android.domain.usecase.application.settings.GetSettingsStateUseCase
import dev.cankolay.twodo.android.domain.usecase.application.settings.UpdateSettingsStateUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: SettingsState = SettingsState(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    getSettings: GetSettingsStateUseCase,
    private val updateSettings: UpdateSettingsStateUseCase,
) : ViewModel() {
    val uiState = getSettings()
        .map { SettingsUiState(settings = it, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    fun update(state: SettingsState) {
        viewModelScope.launch { updateSettings(state = state) }
    }
}
