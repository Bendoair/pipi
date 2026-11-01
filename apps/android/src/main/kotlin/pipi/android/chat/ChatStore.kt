package pipi.android.chat

import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import pipi.android.ui.screen.chat.ChatMock

class ChatStore {
    private val nextId = AtomicLong(1)
    private val _sessions = MutableStateFlow(ChatMock.sessions)
    val sessions: StateFlow<Map<String, ChatSession>> = _sessions.asStateFlow()

    fun ensureSession(peerId: String, username: String) {
        _sessions.update { map ->
            val existing = map[peerId]
            when {
                existing == null ->
                    map + (peerId to ChatSession(peerId = peerId, username = username))
                username.isNotEmpty() && existing.username != username ->
                    map + (peerId to existing.copy(username = username))
                else -> map
            }
        }
    }

    fun send(peerId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        append(peerId = peerId, text = trimmed, isMine = true)
    }

    fun receive(peerId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        append(peerId = peerId, text = trimmed, isMine = false)
    }

    private fun append(peerId: String, text: String, isMine: Boolean) {
        _sessions.update { map ->
            val session = map[peerId] ?: return@update map
            val message = ChatMessage(
                id = "local-${nextId.getAndIncrement()}",
                text = text,
                isMine = isMine,
            )
            map + (
                peerId to session.copy(
                    currentMessages = session.currentMessages + message,
                )
            )
        }
    }
}
