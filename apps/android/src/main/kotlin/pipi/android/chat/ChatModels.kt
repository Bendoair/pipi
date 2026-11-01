package pipi.android.chat

data class ChatMessage(
    val id: String,
    val text: String,
    val isMine: Boolean,
)

data class ChatSession(
    val peerId: String,
    val username: String,
    val logMessages: List<ChatMessage> = emptyList(),
    val currentMessages: List<ChatMessage> = emptyList(),
    /** Peer-link RTT in ms when P2P is up; null until known. */
    val peerPingMs: Int? = null,
)

data class ChatBubble(
    val id: String,
    val text: String,
    val isMine: Boolean,
)

fun List<ChatMessage>.toBubbles(): List<ChatBubble> {
    if (isEmpty()) return emptyList()
    val bubbles = mutableListOf<ChatBubble>()
    var side = first().isMine
    var firstId = first().id
    val texts = mutableListOf(first().text)
    for (message in drop(1)) {
        if (message.isMine == side) {
            texts += message.text
        } else {
            bubbles += ChatBubble(
                id = firstId,
                text = texts.joinToString("\n"),
                isMine = side,
            )
            side = message.isMine
            firstId = message.id
            texts.clear()
            texts += message.text
        }
    }
    bubbles += ChatBubble(
        id = firstId,
        text = texts.joinToString("\n"),
        isMine = side,
    )
    return bubbles
}
