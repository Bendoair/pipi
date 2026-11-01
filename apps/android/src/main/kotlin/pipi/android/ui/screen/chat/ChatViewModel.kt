package pipi.android.ui.screen.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pipi.android.chat.ChatStore
import pipi.android.chat.toBubbles
import pipi.android.p2p.MessagingService

class ChatViewModel(
    private val chatStore: ChatStore,
    private val messagingService: MessagingService,
    private val peerId: String,
    private val mode: ChatMode,
    username: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ChatUiState(
            peerId = peerId,
            username = username,
            mode = mode,
        ),
    )
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        chatStore.ensureSession(peerId = peerId, username = username)
        if (mode == ChatMode.Active) {
            viewModelScope.launch {
                messagingService.ensureConnected(peerId, username)
            }
        }
        viewModelScope.launch {
            chatStore.sessions.collect { sessions ->
                val session = sessions[peerId]
                _uiState.update { state ->
                    state.copy(
                        username = session?.username?.takeIf { it.isNotEmpty() } ?: state.username,
                        logBubbles = session?.logMessages.orEmpty().toBubbles(),
                        currentBubbles = session?.currentMessages.orEmpty().toBubbles(),
                        peerPingMs = session?.peerPingMs,
                    )
                }
            }
        }
    }

    fun onDraftChange(value: String) {
        _uiState.update { it.copy(draft = value) }
    }

    fun onSend() {
        if (mode != ChatMode.Active) return
        val draft = _uiState.value.draft
        if (draft.isBlank()) return
        _uiState.update { it.copy(draft = "") }
        viewModelScope.launch {
            messagingService.sendText(peerId, draft)
        }
    }

    companion object {
        fun factory(
            chatStore: ChatStore,
            messagingService: MessagingService,
            peerId: String,
            mode: ChatMode,
            username: String,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(ChatViewModel::class.java))
                    return ChatViewModel(
                        chatStore = chatStore,
                        messagingService = messagingService,
                        peerId = peerId,
                        mode = mode,
                        username = username,
                    ) as T
                }
            }
    }
}
