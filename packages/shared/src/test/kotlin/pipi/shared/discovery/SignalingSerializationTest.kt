package pipi.shared.discovery

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SignalingSerializationTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun roundTripsOfferAndIce() {
        val offer = SignalEnvelope(
            fromPublicKey = "YQ==",
            toPublicKey = "Yg==",
            sessionId = "s1",
            kind = SignalKind.OFFER,
            sdp = "v=0",
        )
        val ice = SignalEnvelope(
            fromPublicKey = "YQ==",
            toPublicKey = "Yg==",
            sessionId = "s1",
            kind = SignalKind.ICE_CANDIDATE,
            sdpMid = "0",
            sdpMLineIndex = 0,
            candidate = "candidate:1 1 UDP 1 1.2.3.4 9 typ host",
        )
        assertEquals(offer, json.decodeFromString(json.encodeToString(offer)))
        assertEquals(ice, json.decodeFromString(json.encodeToString(ice)))
    }

    @Test
    fun heartbeatResponseIncludesPendingSignals() {
        val peer = PeerPresence(
            username = "ada",
            ip = "203.0.113.1",
            port = 0,
            publicKey = "YQ==",
            visibility = PeerVisibility.DISCOVERABLE,
            lastSeenAt = "2026-11-16T00:00:00Z",
        )
        val response = HeartbeatResponse(
            peer = peer,
            pendingSignals = listOf(
                SignalEnvelope(
                    fromPublicKey = "Yg==",
                    toPublicKey = "YQ==",
                    sessionId = "s1",
                    kind = SignalKind.OFFER,
                    sdp = "v=0",
                ),
            ),
        )
        val decoded = json.decodeFromString<HeartbeatResponse>(json.encodeToString(response))
        assertEquals(1, decoded.pendingSignals.size)
        assertEquals(SignalKind.OFFER, decoded.pendingSignals.single().kind)
    }
}
