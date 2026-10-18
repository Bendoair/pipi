package pipi.android.ui.common

data class StatusBarUiState(
    val userStatus: String = "Online",
    val userAvailable: Boolean = true,
    val connecting: Boolean = false,
    val serverPingMs: Int = 0,
    val activeChatsCount: Int = 0,
    val sectionLabel: String = "",
)
