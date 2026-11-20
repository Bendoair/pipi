package pipi.android.p2p

import android.content.Context
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import pipi.android.discovery.PresenceClient
import pipi.shared.discovery.IceServerConfig
import pipi.shared.discovery.SignalEnvelope
import pipi.shared.discovery.SignalKind
import pipi.shared.discovery.canonicalPublicKey
import pipi.shared.messaging.FrameCodec
import pipi.shared.messaging.PIPI_MSG_ALPN
import pipi.shared.messaging.WireEnvelope
import pipi.shared.messaging.WireEnvelopeType
import pipi.shared.messaging.WireMessage
import pipi.shared.messaging.sessionIdFor
import pipi.shared.messaging.shouldDialAsClient

/**
 * WebRTC DataChannel peer sessions. One session per peer public key.
 * Offer role follows [shouldDialAsClient]; signaling goes through discovery.
 */
class WebRtcSessionManager(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val selfPublicKeyBase64: String,
    private val presenceClient: PresenceClient,
    private val incomingSignals: SharedFlow<List<SignalEnvelope>>,
) {
    private val sessionsMutex = Mutex()
    private val sessions = ConcurrentHashMap<String, PeerRtcSession>()

    private val _links = MutableStateFlow<Map<String, PeerLink>>(emptyMap())
    val links: StateFlow<Map<String, PeerLink>> = _links.asStateFlow()

    private val _events = MutableSharedFlow<PeerEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<PeerEvent> = _events.asSharedFlow()

    private val factoryReady = AtomicBoolean(false)
    private var factory: PeerConnectionFactory? = null
    private var signalJob: Job? = null
    private var cachedIce: List<PeerConnection.IceServer> = emptyList()

    fun start() {
        ensureFactory()
        if (signalJob != null) return
        signalJob = scope.launch {
            incomingSignals.collect { batch ->
                batch.forEach { handleSignal(it) }
            }
        }
    }

    fun stop() {
        signalJob?.cancel()
        signalJob = null
        sessions.keys.toList().forEach { disconnect(it) }
        factory?.dispose()
        factory = null
        factoryReady.set(false)
        _links.value = emptyMap()
    }

    fun isConnected(peerPublicKey: String): Boolean =
        sessions[peerPublicKey]?.isChannelOpen() == true

    suspend fun connect(peerPublicKey: String) {
        val peer = canonicalize(peerPublicKey) ?: peerPublicKey
        if (isConnected(peer)) return
        ensureFactory()
        refreshIceServers()
        val shouldOffer = shouldDialAsClient(selfPublicKeyBase64, peer)
        val session = sessionsMutex.withLock {
            if (isConnected(peer)) return
            sessions[peer]?.let { return }
            PeerRtcSession(peer).also {
                sessions[peer] = it
                it.createPeerConnection()
            }
        }
        if (shouldOffer) {
            session.createOffer()
        }
    }

    suspend fun send(peerPublicKey: String, message: WireMessage) {
        val session = sessions[peerPublicKey] ?: error("not connected to peer")
        session.sendChat(message)
    }

    fun disconnect(peerPublicKey: String) {
        val session = sessions.remove(peerPublicKey) ?: return
        scope.launch {
            runCatching {
                presenceClient.postSignal(
                    SignalEnvelope(
                        fromPublicKey = selfPublicKeyBase64,
                        toPublicKey = peerPublicKey,
                        sessionId = session.sessionId,
                        kind = SignalKind.HANGUP,
                    ),
                )
            }
        }
        session.close()
        _links.update { it - peerPublicKey }
        scope.launch { _events.emit(PeerEvent.Disconnected(peerPublicKey)) }
    }

    private suspend fun handleSignal(envelope: SignalEnvelope) {
        val self = canonicalize(selfPublicKeyBase64) ?: selfPublicKeyBase64
        val to = canonicalize(envelope.toPublicKey) ?: envelope.toPublicKey
        if (to != self) return
        val peer = canonicalize(envelope.fromPublicKey) ?: envelope.fromPublicKey
        if (peer == self) return
        when (envelope.kind) {
            SignalKind.OFFER -> {
                ensureFactory()
                refreshIceServers()
                val session = sessionsMutex.withLock {
                    sessions[peer] ?: PeerRtcSession(peer).also {
                        sessions[peer] = it
                        it.createPeerConnection()
                    }
                }
                session.onRemoteOffer(envelope.sdp.orEmpty())
            }
            SignalKind.ANSWER -> {
                sessions[peer]?.onRemoteAnswer(envelope.sdp.orEmpty())
            }
            SignalKind.ICE_CANDIDATE -> {
                sessions[peer]?.onRemoteIce(envelope)
            }
            SignalKind.HANGUP -> {
                disconnect(peer)
            }
        }
    }

    private fun canonicalize(publicKey: String): String? =
        try {
            canonicalPublicKey(publicKey)
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun ensureFactory() {
        if (factoryReady.get()) return
        synchronized(this) {
            if (factoryReady.get()) return
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions(),
            )
            factory = PeerConnectionFactory.builder()
                .setOptions(PeerConnectionFactory.Options())
                .createPeerConnectionFactory()
            factoryReady.set(true)
        }
    }

    private suspend fun refreshIceServers() {
        if (cachedIce.isNotEmpty()) return
        val response = runCatching { presenceClient.iceServers() }.getOrNull() ?: return
        cachedIce = response.servers.map { it.toRtc() }
    }

    private fun IceServerConfig.toRtc(): PeerConnection.IceServer {
        val builder = PeerConnection.IceServer.builder(urls)
        if (!username.isNullOrBlank() && !credential.isNullOrBlank()) {
            builder.setUsername(username)
            builder.setPassword(credential)
        }
        return builder.createIceServer()
    }

    private inner class PeerRtcSession(
        val peerPublicKey: String,
    ) {
        val sessionId: String = sessionIdFor(selfPublicKeyBase64, peerPublicKey)
        private var peerConnection: PeerConnection? = null
        private var dataChannel: DataChannel? = null
        private val channelOpen = AtomicBoolean(false)
        private val helloSent = AtomicBoolean(false)

        fun isChannelOpen(): Boolean = channelOpen.get()

        fun createPeerConnection() {
            val rtcConfig = PeerConnection.RTCConfiguration(cachedIce).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            }
            val pc = factory!!.createPeerConnection(rtcConfig, PcObserver())
                ?: error("failed to create PeerConnection")
            peerConnection = pc
        }

        fun createOffer() {
            val pc = peerConnection ?: return
            val init = DataChannel.Init().apply { ordered = true }
            val channel = pc.createDataChannel(DATA_CHANNEL_LABEL, init)
            attachDataChannel(channel)
            pc.createOffer(
                object : SdpAdapter() {
                    override fun onCreateSuccess(desc: SessionDescription?) {
                        if (desc == null) return
                        pc.setLocalDescription(
                            object : SdpAdapter() {
                                override fun onSetSuccess() {
                                    scope.launch {
                                        presenceClient.postSignal(
                                            SignalEnvelope(
                                                fromPublicKey = selfPublicKeyBase64,
                                                toPublicKey = peerPublicKey,
                                                sessionId = sessionId,
                                                kind = SignalKind.OFFER,
                                                sdp = desc.description,
                                            ),
                                        )
                                    }
                                }
                            },
                            desc,
                        )
                    }
                },
                MediaConstraints(),
            )
        }

        fun onRemoteOffer(sdp: String) {
            val pc = peerConnection ?: return
            val remote = SessionDescription(SessionDescription.Type.OFFER, sdp)
            pc.setRemoteDescription(
                object : SdpAdapter() {
                    override fun onSetSuccess() {
                        pc.createAnswer(
                            object : SdpAdapter() {
                                override fun onCreateSuccess(desc: SessionDescription?) {
                                    if (desc == null) return
                                    pc.setLocalDescription(
                                        object : SdpAdapter() {
                                            override fun onSetSuccess() {
                                                scope.launch {
                                                    presenceClient.postSignal(
                                                        SignalEnvelope(
                                                            fromPublicKey = selfPublicKeyBase64,
                                                            toPublicKey = peerPublicKey,
                                                            sessionId = sessionId,
                                                            kind = SignalKind.ANSWER,
                                                            sdp = desc.description,
                                                        ),
                                                    )
                                                }
                                            }
                                        },
                                        desc,
                                    )
                                }
                            },
                            MediaConstraints(),
                        )
                    }
                },
                remote,
            )
        }

        fun onRemoteAnswer(sdp: String) {
            val pc = peerConnection ?: return
            pc.setRemoteDescription(
                SdpAdapter(),
                SessionDescription(SessionDescription.Type.ANSWER, sdp),
            )
        }

        fun onRemoteIce(envelope: SignalEnvelope) {
            val candidate = envelope.candidate ?: return
            val mid = envelope.sdpMid
            val index = envelope.sdpMLineIndex ?: 0
            peerConnection?.addIceCandidate(IceCandidate(mid, index, candidate))
        }

        fun sendChat(message: WireMessage) {
            val channel = dataChannel ?: error("data channel not ready")
            require(channelOpen.get()) { "data channel not open" }
            val bytes = FrameCodec.encode(WireEnvelope.chat(message))
            channel.send(DataChannel.Buffer(ByteBuffer.wrap(bytes), true))
        }

        fun close() {
            channelOpen.set(false)
            try {
                dataChannel?.close()
            } catch (_: Exception) {
            }
            dataChannel = null
            try {
                peerConnection?.close()
            } catch (_: Exception) {
            }
            peerConnection = null
        }

        private fun attachDataChannel(channel: DataChannel?) {
            if (channel == null) return
            dataChannel = channel
            channel.registerObserver(DcObserver())
        }

        private fun onChannelOpen() {
            if (!channelOpen.compareAndSet(false, true)) return
            sendHello()
            _links.update {
                it + (peerPublicKey to PeerLink(peerPublicKey = peerPublicKey, pingMs = null))
            }
            scope.launch {
                _events.emit(PeerEvent.Connected(peerPublicKey, pingMs = null))
            }
        }

        private fun sendHello() {
            if (!helloSent.compareAndSet(false, true)) return
            val channel = dataChannel ?: return
            val bytes = FrameCodec.encode(WireEnvelope.hello(selfPublicKeyBase64))
            channel.send(DataChannel.Buffer(ByteBuffer.wrap(bytes), true))
        }

        private fun handleBinary(bytes: ByteArray) {
            val envelope = FrameCodec.decode(bytes) ?: return
            when (envelope.type) {
                WireEnvelopeType.HELLO -> {
                    // Peer bound; session already keyed by expected public key.
                }
                WireEnvelopeType.CHAT -> {
                    val message = envelope.message ?: return
                    scope.launch { _events.emit(PeerEvent.Message(message)) }
                }
            }
        }

        private inner class PcObserver : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) = Unit
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                if (state == PeerConnection.IceConnectionState.FAILED ||
                    state == PeerConnection.IceConnectionState.DISCONNECTED ||
                    state == PeerConnection.IceConnectionState.CLOSED
                ) {
                    if (channelOpen.get()) {
                        channelOpen.set(false)
                        sessions.remove(peerPublicKey)
                        _links.update { it - peerPublicKey }
                        scope.launch { _events.emit(PeerEvent.Disconnected(peerPublicKey)) }
                    }
                }
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) = Unit
            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null) return
                scope.launch {
                    presenceClient.postSignal(
                        SignalEnvelope(
                            fromPublicKey = selfPublicKeyBase64,
                            toPublicKey = peerPublicKey,
                            sessionId = sessionId,
                            kind = SignalKind.ICE_CANDIDATE,
                            sdpMid = candidate.sdpMid,
                            sdpMLineIndex = candidate.sdpMLineIndex,
                            candidate = candidate.sdp,
                        ),
                    )
                }
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: MediaStream?) = Unit
            override fun onRemoveStream(stream: MediaStream?) = Unit
            override fun onDataChannel(channel: DataChannel?) {
                attachDataChannel(channel)
            }
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) = Unit
        }

        private inner class DcObserver : DataChannel.Observer {
            override fun onBufferedAmountChange(previousAmount: Long) = Unit
            override fun onStateChange() {
                val state = dataChannel?.state() ?: return
                if (state == DataChannel.State.OPEN) {
                    onChannelOpen()
                } else if (state == DataChannel.State.CLOSED || state == DataChannel.State.CLOSING) {
                    if (channelOpen.get()) {
                        channelOpen.set(false)
                        sessions.remove(peerPublicKey)
                        _links.update { it - peerPublicKey }
                        scope.launch { _events.emit(PeerEvent.Disconnected(peerPublicKey)) }
                    }
                }
            }
            override fun onMessage(buffer: DataChannel.Buffer?) {
                if (buffer == null) return
                val data = buffer.data
                val bytes = ByteArray(data.remaining())
                data.get(bytes)
                handleBinary(bytes)
            }
        }
    }

    private open class SdpAdapter : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String?) = Unit
        override fun onSetFailure(error: String?) = Unit
    }

    companion object {
        private const val DATA_CHANNEL_LABEL = PIPI_MSG_ALPN
    }
}
