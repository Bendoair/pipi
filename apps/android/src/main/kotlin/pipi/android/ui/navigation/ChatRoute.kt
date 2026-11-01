package pipi.android.ui.navigation

import android.net.Uri
import pipi.android.ui.screen.chat.ChatMode

object ChatRoute {
    const val PATTERN = "chat/{peerId}/{mode}?username={username}"
    const val PEER_ID = "peerId"
    const val MODE = "mode"
    const val USERNAME = "username"

    fun build(peerId: String, mode: ChatMode, username: String): String {
        val modeSegment = when (mode) {
            ChatMode.Active -> "active"
            ChatMode.Logs -> "logs"
        }
        return "chat/${Uri.encode(peerId)}/$modeSegment?username=${Uri.encode(username)}"
    }

    fun parseMode(raw: String?): ChatMode =
        when (raw?.lowercase()) {
            "logs" -> ChatMode.Logs
            else -> ChatMode.Active
        }
}
