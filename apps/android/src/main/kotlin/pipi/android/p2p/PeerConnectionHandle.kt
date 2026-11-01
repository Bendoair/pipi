package pipi.android.p2p

import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pipi.shared.messaging.FrameCodec
import pipi.shared.messaging.WireEnvelope
import pipi.shared.messaging.WireMessage
import tech.kwik.core.QuicConnection
import tech.kwik.core.QuicStream

/**
 * One live QUIC association with a peer. Uses a long-lived bidirectional control stream
 * for HELLO + chat frames.
 */
class PeerConnectionHandle(
    private val connection: QuicConnection,
    private val selfPublicKeyBase64: String,
    private val scope: CoroutineScope,
    private val onPeerBound: (String) -> Unit,
    private val onMessage: (WireMessage) -> Unit,
    private val onClosed: () -> Unit,
    private val onPing: (Int) -> Unit,
) {
    private val closed = AtomicBoolean(false)
    private val peerPublicKey = AtomicReference<String?>(null)
    private val writeMutex = Mutex()
    private var controlOut: java.io.OutputStream? = null
    private var readerJob: Job? = null
    private var pingJob: Job? = null

    val boundPeerPublicKey: String? get() = peerPublicKey.get()

    fun startAsClient() {
        val stream = connection.createStream(true)
        bindControlStream(stream)
        scope.launch(Dispatchers.IO) {
            sendEnvelope(WireEnvelope.hello(selfPublicKeyBase64))
        }
        startPingLoop()
    }

    fun acceptControlStream(stream: QuicStream) {
        if (controlOut != null) {
            // Already have a control stream; ignore extras (one-shot chat not used).
            scope.launch(Dispatchers.IO) {
                try {
                    stream.getInputStream().readAllBytes()
                    stream.outputStream.close()
                } catch (_: Exception) {
                }
            }
            return
        }
        bindControlStream(stream)
        scope.launch(Dispatchers.IO) {
            sendEnvelope(WireEnvelope.hello(selfPublicKeyBase64))
        }
        startPingLoop()
    }

    fun smoothedRttMs(): Int? =
        try {
            connection.stats.smoothedRtt()
        } catch (_: Exception) {
            null
        }

    suspend fun sendChat(message: WireMessage) {
        sendEnvelope(WireEnvelope.chat(message))
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return
        readerJob?.cancel()
        pingJob?.cancel()
        try {
            controlOut?.close()
        } catch (_: Exception) {
        }
        try {
            connection.close()
        } catch (_: Exception) {
        }
        onClosed()
    }

    private fun bindControlStream(stream: QuicStream) {
        controlOut = stream.outputStream
        readerJob = scope.launch(Dispatchers.IO) {
            try {
                val input = stream.inputStream
                while (isActive && !closed.get()) {
                    val envelope = FrameCodec.read(input) ?: break
                    handleEnvelope(envelope)
                }
            } catch (_: Exception) {
            } finally {
                close()
            }
        }
    }

    private fun handleEnvelope(envelope: WireEnvelope) {
        when (envelope.type) {
            pipi.shared.messaging.WireEnvelopeType.HELLO -> {
                val key = envelope.senderPublicKey ?: return
                if (peerPublicKey.compareAndSet(null, key)) {
                    onPeerBound(key)
                }
            }
            pipi.shared.messaging.WireEnvelopeType.CHAT -> {
                val message = envelope.message ?: return
                if (peerPublicKey.get() == null) {
                    peerPublicKey.compareAndSet(null, message.senderPublicKey)
                    peerPublicKey.get()?.let(onPeerBound)
                }
                onMessage(message)
            }
        }
    }

    private suspend fun sendEnvelope(envelope: WireEnvelope) {
        val out = controlOut ?: throw IOException("control stream not ready")
        writeMutex.withLock {
            FrameCodec.write(out, envelope)
        }
    }

    private fun startPingLoop() {
        pingJob = scope.launch(Dispatchers.IO) {
            var ticks = 0
            while (isActive && !closed.get()) {
                smoothedRttMs()?.let(onPing)
                ticks++
                // Refresh QUIC idle timer without inventing a separate heartbeat protocol.
                if (ticks % 10 == 0) {
                    try {
                        sendEnvelope(WireEnvelope.hello(selfPublicKeyBase64))
                    } catch (_: Exception) {
                    }
                }
                delay(2_000)
            }
        }
    }
}
