package pipi.shared.messaging

import pipi.shared.discovery.publicKeyHash

/** Stable WebRTC signaling session id for a peer pair (order-independent). */
fun sessionIdFor(selfPublicKeyBase64: String, peerPublicKeyBase64: String): String {
    val a = publicKeyHash(selfPublicKeyBase64)
    val b = publicKeyHash(peerPublicKeyBase64)
    return if (a <= b) "$a:$b" else "$b:$a"
}
