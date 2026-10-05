package pipi.android.ui.screen.settings

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsMock.state)
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun onNukeClick() {
        _uiState.update { it.copy(showNukeConfirm = true) }
    }

    fun onNukeDismiss() {
        _uiState.update { it.copy(showNukeConfirm = false) }
    }

    fun onNukeConfirm() {
        // Mock shell: identity wipe is not implemented.
        _uiState.update { it.copy(showNukeConfirm = false) }
    }
}
