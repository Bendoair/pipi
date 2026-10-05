package pipi.android.ui.screen.chats

object ChatsMock {
    val state = ChatsUiState(
        active = listOf(
            ChatRow(id = "a1", username = "ada", available = true),
            ChatRow(id = "a2", username = "ben", available = true),
            ChatRow(id = "a3", username = "crew", available = false),
        ),
        logs = listOf(
            ChatRow(id = "l1", username = "casey", available = false),
            ChatRow(id = "l2", username = "dana", available = false),
            ChatRow(id = "l3", username = "eve", available = true),
        ),
    )
}
