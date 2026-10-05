package pipi.android.ui.screen.friends

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FriendsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(FriendsMock.state)
    val uiState: StateFlow<FriendsUiState> = _uiState.asStateFlow()

    fun selectTab(tab: FriendsTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onFriendsQueryChange(query: String) {
        _uiState.update { it.copy(friendsQuery = query) }
    }

    fun onDiscoverQueryChange(query: String) {
        _uiState.update { it.copy(discoverQuery = query) }
    }

    fun onDirectAddClick() {
        _uiState.update { it.copy(showDirectAddDialog = true, directAddUsername = "") }
    }

    fun onDirectAddUsernameChange(username: String) {
        _uiState.update { it.copy(directAddUsername = username) }
    }

    fun onDirectAddDismiss() {
        _uiState.update { it.copy(showDirectAddDialog = false, directAddUsername = "") }
    }

    fun onDirectAddConfirm() {
        // Mock shell: does not persist a friend.
        _uiState.update { it.copy(showDirectAddDialog = false, directAddUsername = "") }
    }

    fun onMessageUser(userId: String) {
        // Mock shell: conversation start is not wired.
    }

    fun onAddUser(userId: String) {
        // Mock shell: add is not wired.
    }
}
