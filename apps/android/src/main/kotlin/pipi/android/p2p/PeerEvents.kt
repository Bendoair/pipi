package pipi.android.p2p

import pipi.shared.messaging.WireMessage

sealed interface PeerEvent {
    data class Connected(val peerPublicKey: String, val pingMs: Int?) : PeerEvent
    data class Disconnected(val peerPublicKey: String) : PeerEvent
    data class Ping(val peerPublicKey: String, val pingMs: Int) : PeerEvent
    data class Message(val message: WireMessage) : PeerEvent
}
