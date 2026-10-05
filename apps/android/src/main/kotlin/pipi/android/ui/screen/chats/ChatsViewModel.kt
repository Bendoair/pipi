package pipi.android.ui.screen.chats

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ChatsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ChatsMock.state)
    val uiState: StateFlow<ChatsUiState> = _uiState.asStateFlow()
}
