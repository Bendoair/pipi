package pipi.server.dashboard

import java.time.Duration
import java.time.Instant
import pipi.dashboard.api.DashboardPeerRow
import pipi.dashboard.api.DashboardSnapshot
import pipi.server.presence.PresenceSnapshot
import pipi.server.presence.StoredPeer
import pipi.shared.discovery.PeerVisibility

fun PresenceSnapshot.toDashboard(startedAt: Instant): DashboardSnapshot {
    val discoverable = peers.count { it.visibility == PeerVisibility.DISCOVERABLE }
    val privatePeers = peers.count { it.visibility == PeerVisibility.PRIVATE }
    return DashboardSnapshot(
        now = now.toString(),
        uptimeSeconds = Duration.between(startedAt, now).seconds.coerceAtLeast(0),
        livePeers = peers.size,
        discoverablePeers = discoverable,
        privatePeers = privatePeers,
        heartbeatsAccepted = heartbeatsAccepted,
        peersEvicted = peersEvicted,
        peers = peers.map { it.toRow() },
    )
}

private fun StoredPeer.toRow(): DashboardPeerRow = DashboardPeerRow(
    username = username,
    ip = ip,
    port = port,
    visibility = visibility.name,
    lastSeenAt = lastSeenAt.toString(),
    publicKey = publicKey,
    publicKeyHash = publicKeyHash,
)
