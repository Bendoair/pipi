package pipi.server.presence

import java.time.Duration
import java.time.Instant
import java.util.Base64
import pipi.shared.discovery.HeartbeatRequest
import pipi.shared.discovery.HeartbeatResponse
import pipi.shared.discovery.PeerPresence
import pipi.shared.discovery.PeerVisibility
import pipi.shared.discovery.SignalEnvelope
import pipi.shared.discovery.canonicalPublicKey
import pipi.shared.discovery.publicKeyHash

private val PRESENCE_TTL: Duration = Duration.ofSeconds(60)
const val PRESENCE_QUERY_LIMIT: Int = 100

data class StoredPeer(
    val username: String,
    val ip: String,
    val port: Int,
    val publicKey: String,
    val publicKeyHash: String,
    val visibility: PeerVisibility,
    val lastSeenAt: Instant,
)

data class PresenceSnapshot(
    val now: Instant,
    val peers: List<StoredPeer>,
    val heartbeatsAccepted: Long,
    val peersEvicted: Long,
)

sealed interface HeartbeatResult {
    data class Accepted(val response: HeartbeatResponse) : HeartbeatResult
    data class Rejected(val message: String) : HeartbeatResult
}

sealed interface QueryResult {
    data class Ok(val peers: List<PeerPresence>) : QueryResult
    data object Empty : QueryResult
    data object TooMany : QueryResult
}

class PresenceRegistry(
    private val clock: () -> Instant = Instant::now,
    private val signals: SignalQueue = SignalQueue(clock),
) {
    private val peers = linkedMapOf<String, StoredPeer>()
    private val lock = Any()
    var heartbeatsAccepted: Long = 0
        private set
    var peersEvicted: Long = 0
        private set

    /**
     * @param observedIp HTTP remote address when available; preferred over client-reported [HeartbeatRequest.ip]
     * for the dashboard when the client leaves ip empty.
     */
    fun heartbeat(request: HeartbeatRequest, observedIp: String? = null): HeartbeatResult = synchronized(lock) {
        sweep()
        val username = request.username.trim()
        val publicKeyInput = request.publicKey.trim()
        val rejection = rejection(username, publicKeyInput)
        if (rejection != null) return HeartbeatResult.Rejected(rejection)

        val reportedIp = request.ip.trim()
        val ip = when {
            reportedIp.isNotEmpty() -> reportedIp
            !observedIp.isNullOrBlank() -> observedIp.trim()
            else -> ""
        }
        val port = if (request.port in 1..65535) request.port else 0

        val publicKey = canonicalPublicKey(publicKeyInput)
        val now = clock()
        val stored = StoredPeer(
            username = username,
            ip = ip,
            port = port,
            publicKey = publicKey,
            publicKeyHash = publicKeyHash(publicKey),
            visibility = request.visibility,
            lastSeenAt = now,
        )
        peers[publicKey] = stored
        heartbeatsAccepted += 1
        val pending = signals.drain(publicKey)
        HeartbeatResult.Accepted(
            HeartbeatResponse(
                peer = stored.toPresence(),
                pendingSignals = pending,
            ),
        )
    }

    fun enqueueSignal(envelope: SignalEnvelope): String? = signals.enqueue(envelope)

    fun drainSignals(publicKey: String): List<SignalEnvelope> = signals.drain(publicKey)

    fun query(publicKeys: List<String>): QueryResult = synchronized(lock) {
        sweep()
        val keyIds = publicKeys.map { it.trim() }.filter { it.isNotEmpty() }
        if (keyIds.isEmpty()) return QueryResult.Empty
        if (keyIds.size > PRESENCE_QUERY_LIMIT) return QueryResult.TooMany

        val found = linkedMapOf<String, StoredPeer>()
        for (publicKey in keyIds) {
            val canonical = canonicalOrNull(publicKey) ?: continue
            val peer = peers[canonical] ?: continue
            found.putIfAbsent(peer.publicKey, peer)
        }
        QueryResult.Ok(found.values.map { it.toPresence() })
    }

    /** Live matches for `username#publicKeyHash`, or null when the token is missing or malformed. */
    fun direct(token: String): List<PeerPresence>? = synchronized(lock) {
        sweep()
        val parsed = parseDirectToken(token) ?: return null
        val (username, keyHash) = parsed
        val matches = peers.values.filter { peer ->
            peer.username == username && peer.publicKeyHash == keyHash
        }
        if (matches.isEmpty()) return null
        matches
            .sortedByDescending { it.lastSeenAt }
            .map { it.toPresence() }
    }

    /** Live peers listed for everyone online. [PeerVisibility.PRIVATE] peers are omitted. */
    fun directory(): List<PeerPresence> = synchronized(lock) {
        sweep()
        peers.values
            .filter { it.visibility == PeerVisibility.DISCOVERABLE }
            .sortedByDescending { it.lastSeenAt }
            .map { it.toPresence() }
    }

    fun snapshot(): PresenceSnapshot = synchronized(lock) {
        sweep()
        PresenceSnapshot(
            now = clock(),
            peers = peers.values.sortedByDescending { it.lastSeenAt },
            heartbeatsAccepted = heartbeatsAccepted,
            peersEvicted = peersEvicted,
        )
    }

    private fun sweep() {
        val now = clock()
        val expired = peers.values.filter { peer ->
            Duration.between(peer.lastSeenAt, now) > PRESENCE_TTL
        }
        if (expired.isEmpty()) return
        expired.forEach { peer -> peers.remove(peer.publicKey) }
        peersEvicted += expired.size
    }
}

private fun rejection(
    username: String,
    publicKey: String,
): String? {
    if (username.isEmpty()) return "username is required"
    if (username.contains('#')) return "username cannot contain #"
    val keyBytes = try {
        Base64.getDecoder().decode(publicKey)
    } catch (_: IllegalArgumentException) {
        return "publicKey must be base64"
    }
    if (keyBytes.isEmpty()) return "publicKey is required"
    return null
}

private fun canonicalOrNull(publicKey: String): String? =
    try {
        canonicalPublicKey(publicKey)
    } catch (_: IllegalArgumentException) {
        null
    }

private fun parseDirectToken(token: String): Pair<String, String>? {
    val parts = token.split('#')
    if (parts.size != 2) return null
    val username = parts[0].trim()
    val keyHash = parts[1].trim().lowercase()
    if (username.isEmpty() || keyHash.isEmpty()) return null
    return username to keyHash
}

private fun StoredPeer.toPresence(): PeerPresence = PeerPresence(
    username = username,
    ip = ip,
    port = port,
    publicKey = publicKey,
    visibility = visibility,
    lastSeenAt = lastSeenAt.toString(),
)
