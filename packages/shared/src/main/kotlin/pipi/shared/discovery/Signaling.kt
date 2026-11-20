package pipi.shared.discovery

import kotlinx.serialization.Serializable

/** WebRTC signaling payload carried by discovery (never message plaintext). */
@Serializable
enum class SignalKind {
    OFFER,
    ANSWER,
    ICE_CANDIDATE,
    HANGUP,
}

@Serializable
data class SignalEnvelope(
    val fromPublicKey: String,
    val toPublicKey: String,
    val sessionId: String,
    val kind: SignalKind,
    /** SDP for offer/answer; ICE candidate string for ICE_CANDIDATE; unused for HANGUP. */
    val sdp: String? = null,
    val sdpMid: String? = null,
    val sdpMLineIndex: Int? = null,
    val candidate: String? = null,
)

@Serializable
data class IceServerConfig(
    val urls: List<String>,
    val username: String? = null,
    val credential: String? = null,
)

@Serializable
data class IceServersResponse(
    val servers: List<IceServerConfig>,
)

/** Heartbeat ack: echoed presence plus any pending WebRTC signals for this peer. */
@Serializable
data class HeartbeatResponse(
    val peer: PeerPresence,
    val pendingSignals: List<SignalEnvelope> = emptyList(),
)

@Serializable
data class SignalDrainRequest(
    val publicKey: String,
)

@Serializable
data class SignalDrainResponse(
    val signals: List<SignalEnvelope> = emptyList(),
)
