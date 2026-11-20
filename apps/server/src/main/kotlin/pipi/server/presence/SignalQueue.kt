package pipi.server.presence

import java.time.Duration
import java.time.Instant
import pipi.shared.discovery.SignalEnvelope
import pipi.shared.discovery.canonicalPublicKey

private val SIGNAL_TTL: Duration = Duration.ofSeconds(60)

data class QueuedSignal(
    val envelope: SignalEnvelope,
    val enqueuedAt: Instant,
)

class SignalQueue(
    private val clock: () -> Instant = Instant::now,
) {
    private val byRecipient = linkedMapOf<String, MutableList<QueuedSignal>>()
    private val lock = Any()

    fun enqueue(envelope: SignalEnvelope): String? = synchronized(lock) {
        sweep()
        val to = canonicalOrNull(envelope.toPublicKey) ?: return "toPublicKey must be base64"
        val from = canonicalOrNull(envelope.fromPublicKey) ?: return "fromPublicKey must be base64"
        if (envelope.sessionId.isBlank()) return "sessionId is required"
        val normalized = envelope.copy(fromPublicKey = from, toPublicKey = to)
        val bucket = byRecipient.getOrPut(to) { mutableListOf() }
        bucket += QueuedSignal(normalized, clock())
        null
    }

    fun drain(publicKey: String): List<SignalEnvelope> = synchronized(lock) {
        sweep()
        val canonical = canonicalOrNull(publicKey) ?: return emptyList()
        val pending = byRecipient.remove(canonical) ?: return emptyList()
        pending.map { it.envelope }
    }

    private fun sweep() {
        val now = clock()
        val emptyKeys = mutableListOf<String>()
        for ((key, list) in byRecipient) {
            list.removeAll { Duration.between(it.enqueuedAt, now) > SIGNAL_TTL }
            if (list.isEmpty()) emptyKeys += key
        }
        emptyKeys.forEach { byRecipient.remove(it) }
    }
}

private fun canonicalOrNull(publicKey: String): String? =
    try {
        canonicalPublicKey(publicKey)
    } catch (_: IllegalArgumentException) {
        null
    }
