package pipi.shared.discovery

import java.security.MessageDigest
import java.util.Base64
import kotlinx.serialization.Serializable

/**
 * Whether a live peer is listed for everyone online.
 * [PRIVATE] peers are still reachable by a direct-add token or a known public key.
 */
@Serializable
enum class PeerVisibility {
    PRIVATE,
    DISCOVERABLE,
}

/**
 * What a peer sends to stay present. The private key, and any hash of it, is never included.
 * [ip]/[port] are optional hints for the operator dashboard; they are not the WebRTC dial target.
 */
@Serializable
data class HeartbeatRequest(
    val username: String,
    val ip: String = "",
    val port: Int = 0,
    val publicKey: String,
    val visibility: PeerVisibility,
)

/** Friend-list lookup by public key. Unknown ids are omitted from the result. */
@Serializable
data class PresenceQueryRequest(
    val publicKeys: List<String> = emptyList(),
)

/** Direct add. [token] is `username#` plus [publicKeyHash] of that peer's public key. */
@Serializable
data class DirectAddRequest(
    val token: String,
)

/**
 * Live peer as returned to clients.
 * The public-key hash is not included; callers derive it with [publicKeyHash].
 */
@Serializable
data class PeerPresence(
    val username: String,
    val ip: String,
    val port: Int,
    val publicKey: String,
    val visibility: PeerVisibility,
    val lastSeenAt: String,
)

@Serializable
data class PresencePeersResponse(
    val peers: List<PeerPresence>,
)

private const val HEX = "0123456789abcdef"

/**
 * Lowercase hex SHA-256 of the decoded public key bytes.
 * The server and the client both call this. The hash is not a heartbeat field.
 */
fun publicKeyHash(publicKeyBase64: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(decodePublicKey(publicKeyBase64))
    return buildString(digest.size * 2) {
        for (byte in digest) {
            val value = byte.toInt() and 0xff
            append(HEX[value ushr 4])
            append(HEX[value and 0x0f])
        }
    }
}

fun decodePublicKey(publicKeyBase64: String): ByteArray =
    Base64.getDecoder().decode(publicKeyBase64)

/** Standard base64 of the decoded key bytes, so equivalent encodings share one identity. */
fun canonicalPublicKey(publicKeyBase64: String): String =
    Base64.getEncoder().encodeToString(decodePublicKey(publicKeyBase64))
