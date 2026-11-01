package pipi.android.p2p

data class PeerLink(
    val peerPublicKey: String,
    val pingMs: Int? = null,
)
