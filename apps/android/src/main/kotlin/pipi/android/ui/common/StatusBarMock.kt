package pipi.android.ui.common

data class StatusBarUiState(
    val userStatus: String = "Online",
    val userAvailable: Boolean = true,
    val serverPingMs: Int = 42,
    val activeChatsCount: Int = 3,
)

object StatusBarMock {
    val state = StatusBarUiState(
        userStatus = "Online",
        userAvailable = true,
        serverPingMs = 42,
        activeChatsCount = 3,
    )
}
