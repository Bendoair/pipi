package pipi.android.ui.screen.chat

import pipi.android.chat.ChatBubble

enum class ChatMode {
    Active,
    Logs,
}

data class ChatUiState(
    val peerId: String = "",
    val username: String = "",
    val mode: ChatMode = ChatMode.Active,
    val draft: String = "",
    val logBubbles: List<ChatBubble> = emptyList(),
    val currentBubbles: List<ChatBubble> = emptyList(),
    val peerPingMs: Int? = null,
)
