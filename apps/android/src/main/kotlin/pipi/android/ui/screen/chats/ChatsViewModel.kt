package pipi.android.ui.screen.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pipi.android.chat.ChatStore
import pipi.android.p2p.WebRtcSessionManager

class ChatsViewModel(
    chatStore: ChatStore,
    peers: WebRtcSessionManager,
) : ViewModel() {
    val uiState: StateFlow<ChatsUiState> = combine(
        chatStore.sessions,
        peers.links,
    ) { sessions, links ->
        val active = links.keys.map { peerId ->
            val session = sessions[peerId]
            ChatRow(
                id = peerId,
                username = session?.username?.takeIf { it.isNotEmpty() } ?: "peer",
                available = true,
            )
        }.sortedBy { it.username.lowercase() }

        val activeIds = links.keys
        val logs = sessions.values
            .filter { session ->
                session.peerId !in activeIds &&
                    (session.logMessages.isNotEmpty() || session.currentMessages.isNotEmpty())
            }
            .map { session ->
                ChatRow(
                    id = session.peerId,
                    username = session.username.ifEmpty { "peer" },
                    available = false,
                )
            }
            .sortedBy { it.username.lowercase() }

        ChatsUiState(active = active, logs = logs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatsUiState(),
    )

    companion object {
        fun factory(
            chatStore: ChatStore,
            peers: WebRtcSessionManager,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(ChatsViewModel::class.java))
                    return ChatsViewModel(chatStore = chatStore, peers = peers) as T
                }
            }
    }
}
