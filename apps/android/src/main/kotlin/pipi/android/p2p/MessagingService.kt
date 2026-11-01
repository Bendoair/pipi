package pipi.android.p2p

import java.util.Base64
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pipi.android.chat.ChatStore
import pipi.android.discovery.PresenceClient
import pipi.android.discovery.SettingsStore
import pipi.android.discovery.resolve
import pipi.shared.crypto.DeviceIdentity
import pipi.shared.crypto.EncryptionService
import pipi.shared.messaging.toCipherPayload
import pipi.shared.messaging.wireMessage

/**
 * Bridges presence → QUIC → encrypt/decrypt → [ChatStore].
 */
class MessagingService(
    private val scope: CoroutineScope,
    private val encryptionService: EncryptionService,
    private val identity: DeviceIdentity,
    private val chatStore: ChatStore,
    private val presenceClient: PresenceClient,
    private val settingsStore: SettingsStore,
    val peers: PeerSessionManager,
) {
    private val selfPublicKeyBase64: String =
        Base64.getEncoder().encodeToString(identity.publicKey)
    private val started = AtomicBoolean(false)
    private var eventsJob: Job? = null

    fun start() {
        val port = settingsStore.settings.value.resolve().peerPort
        peers.start(port)
        if (!started.compareAndSet(false, true)) return
        eventsJob = scope.launch {
            peers.events.collect { event ->
                when (event) {
                    is PeerEvent.Connected -> {
                        chatStore.ensureSession(event.peerPublicKey, username = "")
                        chatStore.updatePing(event.peerPublicKey, event.pingMs)
                    }
                    is PeerEvent.Disconnected -> chatStore.onDisconnect(event.peerPublicKey)
                    is PeerEvent.Ping -> chatStore.updatePing(event.peerPublicKey, event.pingMs)
                    is PeerEvent.Message -> handleIncoming(event)
                }
            }
        }
    }

    fun stop() {
        eventsJob?.cancel()
        eventsJob = null
        started.set(false)
        peers.stop()
    }

    fun restartListener() {
        val port = settingsStore.settings.value.resolve().peerPort
        peers.start(port)
    }

    suspend fun ensureConnected(peerPublicKey: String, username: String) {
        chatStore.ensureSession(peerPublicKey, username)
        if (peers.isConnected(peerPublicKey)) return
        val live = presenceClient.query(listOf(peerPublicKey)).firstOrNull() ?: return
        chatStore.ensureSession(peerPublicKey, live.username.ifEmpty { username })
        peers.connect(live.publicKey, live.ip, live.port)
    }

    suspend fun sendText(peerPublicKey: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (!peers.isConnected(peerPublicKey)) {
            ensureConnected(
                peerPublicKey,
                chatStore.sessions.value[peerPublicKey]?.username.orEmpty(),
            )
        }
        val peerKeyBytes = Base64.getDecoder().decode(peerPublicKey)
        val payload = encryptionService.encrypt(trimmed.encodeToByteArray(), peerKeyBytes)
        val id = UUID.randomUUID().toString()
        val wire = wireMessage(
            id = id,
            senderPublicKeyBase64 = selfPublicKeyBase64,
            payload = payload,
            sentAtEpochMs = System.currentTimeMillis(),
        )
        chatStore.appendOutgoing(peerPublicKey, id = id, text = trimmed)
        peers.send(peerPublicKey, wire)
    }

    private fun handleIncoming(event: PeerEvent.Message) {
        val message = event.message
        val peerId = message.senderPublicKey
        chatStore.ensureSession(peerId, username = "")
        val plaintext = try {
            encryptionService.decrypt(message.toCipherPayload()).decodeToString()
        } catch (_: Exception) {
            return
        }
        chatStore.appendIncoming(peerId, id = message.id, text = plaintext)
    }
}
