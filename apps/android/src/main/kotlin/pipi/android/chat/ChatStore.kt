package pipi.android.chat

import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ChatStore(
    private val persistence: ChatPersistence? = null,
) {
    private val nextId = AtomicLong(1)
    private val _sessions = MutableStateFlow(persistence?.load().orEmpty())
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
        persist()
    }

    /** Local-only send used by tests; production send goes through [pipi.android.p2p.MessagingService]. */
    fun send(peerId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        appendOutgoing(peerId, id = "local-${nextId.getAndIncrement()}", text = trimmed)
    }

    fun receive(peerId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        appendIncoming(peerId, id = "local-${nextId.getAndIncrement()}", text = trimmed)
    }

    fun appendOutgoing(peerId: String, id: String, text: String) {
        append(peerId = peerId, id = id, text = text, isMine = true)
    }

    fun appendIncoming(peerId: String, id: String, text: String) {
        append(peerId = peerId, id = id, text = text, isMine = false)
    }

    fun updatePing(peerId: String, pingMs: Int?) {
        _sessions.update { map ->
            val session = map[peerId] ?: return@update map
            if (session.peerPingMs == pingMs) map
            else map + (peerId to session.copy(peerPingMs = pingMs))
        }
    }

    fun onDisconnect(peerId: String) {
        _sessions.update { map ->
            val session = map[peerId] ?: return@update map
            if (session.currentMessages.isEmpty() && session.peerPingMs == null) map
            else {
                map + (
                    peerId to session.copy(
                        logMessages = session.logMessages + session.currentMessages,
                        currentMessages = emptyList(),
                        peerPingMs = null,
                    )
                )
            }
        }
        persist()
    }

    private fun append(peerId: String, id: String, text: String, isMine: Boolean) {
        _sessions.update { map ->
            val session = map[peerId] ?: ChatSession(peerId = peerId, username = "")
            val message = ChatMessage(id = id, text = text, isMine = isMine)
            map + (
                peerId to session.copy(
                    currentMessages = session.currentMessages + message,
                )
            )
        }
        persist()
    }

    private fun persist() {
        persistence?.save(_sessions.value)
    }
}
