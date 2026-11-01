package pipi.android.p2p

import java.net.URI
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pipi.shared.messaging.PIPI_MSG_ALPN
import pipi.shared.messaging.WireMessage
import pipi.shared.messaging.shouldDialAsClient
import tech.kwik.core.QuicClientConnection
import tech.kwik.core.QuicConnection
import tech.kwik.core.QuicStream
import tech.kwik.core.log.NullLogger
import tech.kwik.core.server.ApplicationProtocolConnection
import tech.kwik.core.server.ApplicationProtocolConnectionFactory
import tech.kwik.core.server.ServerConnectionConfig
import tech.kwik.core.server.ServerConnector

/**
 * Listens for inbound QUIC peers and dials outbound using discovery ip:port.
 * One session per peer public key; dial races resolve via [shouldDialAsClient].
 */
class PeerSessionManager(
    private val scope: CoroutineScope,
    private val selfPublicKeyBase64: String,
) {
    private val linksMutex = Mutex()
    private val handlesByPeer = ConcurrentHashMap<String, PeerConnectionHandle>()
    private val unboundInbound = ConcurrentHashMap.newKeySet<PeerConnectionHandle>()

    private val _links = MutableStateFlow<Map<String, PeerLink>>(emptyMap())
    val links: StateFlow<Map<String, PeerLink>> = _links.asStateFlow()

    private val _events = MutableSharedFlow<PeerEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<PeerEvent> = _events.asSharedFlow()

    private var serverConnector: ServerConnector? = null
    private var startedPort: Int? = null

    fun start(port: Int) {
        if (serverConnector != null && startedPort == port) return
        stopListenerOnly()
        val keyStore = SelfSignedQuicCert.createKeyStore().first
        val config = ServerConnectionConfig.builder()
            .maxOpenPeerInitiatedBidirectionalStreams(32)
            .maxOpenPeerInitiatedUnidirectionalStreams(0)
            .build()
        val connector = ServerConnector.builder()
            .withPort(port)
            .withKeyStore(
                keyStore,
                SelfSignedQuicCert.ALIAS,
                SelfSignedQuicCert.password(),
                // Android's ECParameterSpec often fails agent15's auto curve match;
                // pass the named curve we generated the cert with.
                SelfSignedQuicCert.CURVE_NAME,
            )
            .withConfiguration(config)
            .withLogger(NullLogger())
            .build()
        connector.registerApplicationProtocol(PIPI_MSG_ALPN, InboundFactory())
        connector.start()
        serverConnector = connector
        startedPort = port
    }

    fun stop() {
        handlesByPeer.keys.toList().forEach { peer ->
            handlesByPeer.remove(peer)?.close()
        }
        unboundInbound.toList().forEach { it.close() }
        unboundInbound.clear()
        stopListenerOnly()
        _links.value = emptyMap()
    }

    private fun stopListenerOnly() {
        try {
            serverConnector?.close()
        } catch (_: Exception) {
        }
        serverConnector = null
        startedPort = null
    }

    fun isConnected(peerPublicKey: String): Boolean = handlesByPeer.containsKey(peerPublicKey)

    suspend fun connect(peerPublicKey: String, ip: String, port: Int) {
        if (handlesByPeer.containsKey(peerPublicKey)) return
        if (!shouldDialAsClient(selfPublicKeyBase64, peerPublicKey)) {
            // Prefer accepting inbound; still dial as fallback so LAN works when the
            // peer never initiates (e.g. they opened Logs only).
        }
        linksMutex.withLock {
            if (handlesByPeer.containsKey(peerPublicKey)) return
            val connection = QuicClientConnection.newBuilder()
                .uri(URI.create("https://$ip:$port"))
                .applicationProtocol(PIPI_MSG_ALPN)
                .noServerCertificateCheck()
                .connectTimeout(Duration.ofSeconds(8))
                .maxIdleTimeout(Duration.ofSeconds(120))
                .logger(NullLogger())
                .build()
            connection.connect()
            val handle = createHandle(connection)
            handle.startAsClient()
            // Bound peer key arrives via HELLO; register tentatively under expected key.
            registerHandle(peerPublicKey, handle)
        }
    }

    suspend fun send(peerPublicKey: String, message: WireMessage) {
        val handle = handlesByPeer[peerPublicKey]
            ?: error("not connected to peer")
        handle.sendChat(message)
    }

    fun disconnect(peerPublicKey: String) {
        handlesByPeer.remove(peerPublicKey)?.close()
        _links.update { it - peerPublicKey }
        scope.launch { _events.emit(PeerEvent.Disconnected(peerPublicKey)) }
    }

    private fun createHandle(connection: QuicConnection): PeerConnectionHandle {
        lateinit var handle: PeerConnectionHandle
        handle = PeerConnectionHandle(
            connection = connection,
            selfPublicKeyBase64 = selfPublicKeyBase64,
            scope = scope,
            onPeerBound = { key -> onPeerBound(handle, key) },
            onMessage = { message ->
                scope.launch { _events.emit(PeerEvent.Message(message)) }
            },
            onClosed = { onHandleClosed(handle) },
            onPing = { ping ->
                val peer = handle.boundPeerPublicKey ?: return@PeerConnectionHandle
                _links.update { current ->
                    val existing = current[peer] ?: return@update current
                    current + (peer to existing.copy(pingMs = ping))
                }
                scope.launch { _events.emit(PeerEvent.Ping(peer, ping)) }
            },
        )
        return handle
    }

    private fun registerHandle(peerPublicKey: String, handle: PeerConnectionHandle) {
        val previous = handlesByPeer.put(peerPublicKey, handle)
        if (previous != null && previous !== handle) {
            previous.close()
        }
        unboundInbound.remove(handle)
        _links.update { it + (peerPublicKey to PeerLink(peerPublicKey = peerPublicKey, pingMs = handle.smoothedRttMs())) }
        scope.launch {
            _events.emit(PeerEvent.Connected(peerPublicKey, handle.smoothedRttMs()))
        }
    }

    private fun onPeerBound(handle: PeerConnectionHandle, peerPublicKey: String) {
        val existing = handlesByPeer[peerPublicKey]
        if (existing != null && existing !== handle) {
            val keepInbound = !shouldDialAsClient(selfPublicKeyBase64, peerPublicKey)
            if (keepInbound) {
                // We should be the server; drop our outbound if this is inbound.
                if (unboundInbound.contains(handle) || existing !== handle) {
                    existing.close()
                    registerHandle(peerPublicKey, handle)
                }
            } else {
                // We should keep outbound; drop this inbound duplicate.
                if (existing !== handle) {
                    handle.close()
                    return
                }
            }
            return
        }
        registerHandle(peerPublicKey, handle)
    }

    private fun onHandleClosed(handle: PeerConnectionHandle) {
        unboundInbound.remove(handle)
        val peer = handle.boundPeerPublicKey
            ?: handlesByPeer.entries.firstOrNull { it.value === handle }?.key
        if (peer != null && handlesByPeer[peer] === handle) {
            handlesByPeer.remove(peer)
            _links.update { it - peer }
            scope.launch { _events.emit(PeerEvent.Disconnected(peer)) }
        }
    }

    private inner class InboundFactory : ApplicationProtocolConnectionFactory {
        override fun createConnection(protocol: String, quicConnection: QuicConnection): ApplicationProtocolConnection {
            val handle = createHandle(quicConnection)
            unboundInbound.add(handle)
            return object : ApplicationProtocolConnection {
                override fun acceptPeerInitiatedStream(stream: QuicStream) {
                    handle.acceptControlStream(stream)
                }
            }
        }

        override fun maxConcurrentPeerInitiatedUnidirectionalStreams(): Int = 0

        override fun maxConcurrentPeerInitiatedBidirectionalStreams(): Int = Int.MAX_VALUE
    }
}
