package pipi.shared.messaging

import pipi.shared.discovery.publicKeyHash

/**
 * When both peers dial, the side with the lexicographically smaller public-key hash
 * keeps its outbound connection; the other drops outbound and accepts inbound.
 */
fun shouldDialAsClient(selfPublicKeyBase64: String, peerPublicKeyBase64: String): Boolean =
    publicKeyHash(selfPublicKeyBase64) < publicKeyHash(peerPublicKeyBase64)
