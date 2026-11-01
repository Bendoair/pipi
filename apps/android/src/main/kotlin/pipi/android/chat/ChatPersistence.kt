package pipi.android.chat

import java.io.File
import java.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pipi.shared.crypto.EncryptionService
import pipi.shared.messaging.toCipherPayload
import pipi.shared.messaging.wireMessage

@Serializable
data class PersistedChatMessage(
    val id: String,
    val text: String,
    val isMine: Boolean,
)

@Serializable
data class PersistedChatSession(
    val peerId: String,
    val username: String,
    val logMessages: List<PersistedChatMessage> = emptyList(),
    val currentMessages: List<PersistedChatMessage> = emptyList(),
)

@Serializable
data class PersistedChatBlob(
    val sessions: List<PersistedChatSession> = emptyList(),
)

class ChatPersistence(
    private val file: File,
    private val encryptionService: EncryptionService,
    private val selfPublicKey: ByteArray,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun load(): Map<String, ChatSession> {
        if (!file.exists()) return emptyMap()
        val raw = file.readBytes()
        if (raw.isEmpty()) return emptyMap()
        return try {
            val payload = decodeStored(raw)
            val plaintext = encryptionService.decrypt(payload)
            val blob = json.decodeFromString(PersistedChatBlob.serializer(), plaintext.decodeToString())
            blob.sessions.associate { session ->
                session.peerId to ChatSession(
                    peerId = session.peerId,
                    username = session.username,
                    logMessages = session.logMessages.map { it.toModel() },
                    currentMessages = session.currentMessages.map { it.toModel() },
                    peerPingMs = null,
                )
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun save(sessions: Map<String, ChatSession>) {
        val blob = PersistedChatBlob(
            sessions = sessions.values.map { session ->
                PersistedChatSession(
                    peerId = session.peerId,
                    username = session.username,
                    logMessages = session.logMessages.map { it.toPersisted() },
                    // Persist folded history only; live segment is also saved so crash mid-session
                    // does not lose messages (on next launch they appear as current until disconnect).
                    currentMessages = session.currentMessages.map { it.toPersisted() },
                )
            },
        )
        val plaintext = json.encodeToString(blob).encodeToByteArray()
        val payload = encryptionService.encrypt(plaintext, selfPublicKey)
        file.parentFile?.mkdirs()
        file.writeBytes(encodeStored(payload))
    }

    private fun encodeStored(payload: pipi.shared.crypto.CipherPayload): ByteArray {
        val wire = wireMessage(
            id = "store",
            senderPublicKeyBase64 = Base64.getEncoder().encodeToString(selfPublicKey),
            payload = payload,
            sentAtEpochMs = 0L,
        )
        return json.encodeToString(wire).encodeToByteArray()
    }

    private fun decodeStored(raw: ByteArray): pipi.shared.crypto.CipherPayload {
        val wire = json.decodeFromString(pipi.shared.messaging.WireMessage.serializer(), raw.decodeToString())
        return wire.toCipherPayload()
    }

    private fun ChatMessage.toPersisted() =
        PersistedChatMessage(id = id, text = text, isMine = isMine)

    private fun PersistedChatMessage.toModel() =
        ChatMessage(id = id, text = text, isMine = isMine)
}
