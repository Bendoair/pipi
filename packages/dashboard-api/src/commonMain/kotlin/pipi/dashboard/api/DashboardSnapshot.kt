package pipi.dashboard.api

import kotlinx.serialization.Serializable

@Serializable
data class DashboardPeerRow(
    val username: String,
    val ip: String,
    val port: Int,
    /** `DISCOVERABLE` or `PRIVATE`. */
    val visibility: String,
    val lastSeenAt: String,
    val publicKey: String,
    val publicKeyHash: String,
)

@Serializable
data class DashboardSnapshot(
    val now: String,
    val uptimeSeconds: Long,
    val livePeers: Int,
    val discoverablePeers: Int,
    val privatePeers: Int,
    val heartbeatsAccepted: Long,
    val peersEvicted: Long,
    val peers: List<DashboardPeerRow>,
)
