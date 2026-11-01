package pipi.android.ui.screen.chat

import pipi.android.chat.ChatMessage
import pipi.android.chat.ChatSession

/** Temporary seed data for ChatStore; delete when real history lands. */
object ChatMock {
    val sessions: Map<String, ChatSession> = listOf(
        session(
            peerId = "a1",
            username = "ada",
            peerPingMs = 28,
            logs = listOf(
                msg("a1-l1", "hey — still on for the sync?", isMine = true),
                msg("a1-l2", "yeah, give me five", isMine = false),
                msg("a1-l3", "ping me when you're free", isMine = false),
            ),
            current = listOf(
                msg("a1-c1", "I'm here now", isMine = true),
                msg("a1-c2", "cool, opening the notes", isMine = false),
            ),
        ),
        session(
            peerId = "a2",
            username = "ben",
            peerPingMs = 41,
            logs = listOf(
                msg("a2-l1", "shipped the build", isMine = false),
                msg("a2-l2", "nice", isMine = true),
            ),
            current = listOf(
                msg("a2-c1", "any blockers?", isMine = true),
            ),
        ),
        session(
            peerId = "a3",
            username = "crew",
            peerPingMs = null,
            logs = listOf(
                msg("a3-l1", "offline for the afternoon", isMine = false),
            ),
            current = emptyList(),
        ),
        session(
            peerId = "l1",
            username = "casey",
            peerPingMs = null,
            logs = listOf(
                msg("l1-l1", "last thread from last week", isMine = true),
                msg("l1-l2", "catch you later", isMine = false),
                msg("l1-l3", "archived — thanks", isMine = true),
            ),
            current = emptyList(),
        ),
        session(
            peerId = "l2",
            username = "dana",
            peerPingMs = null,
            logs = listOf(
                msg("l2-l1", "map looks good", isMine = false),
                msg("l2-l2", "shipping tomorrow", isMine = false),
            ),
            current = emptyList(),
        ),
        session(
            peerId = "l3",
            username = "eve",
            peerPingMs = 19,
            logs = listOf(
                msg("l3-l1", "keys rotated", isMine = true),
                msg("l3-l2", "ack", isMine = false),
            ),
            current = emptyList(),
        ),
    ).associateBy { it.peerId }

    private fun session(
        peerId: String,
        username: String,
        logs: List<ChatMessage>,
        current: List<ChatMessage>,
        peerPingMs: Int? = null,
    ) = ChatSession(
        peerId = peerId,
        username = username,
        logMessages = logs,
        currentMessages = current,
        peerPingMs = peerPingMs,
    )

    private fun msg(id: String, text: String, isMine: Boolean) =
        ChatMessage(id = id, text = text, isMine = isMine)
}
