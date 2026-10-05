package pipi.android.ui.screen.chats

data class ChatRow(
    val id: String,
    val username: String,
    val available: Boolean,
)

data class ChatsUiState(
    val active: List<ChatRow> = emptyList(),
    val logs: List<ChatRow> = emptyList(),
)
