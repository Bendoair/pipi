package pipi.server

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import java.time.Instant
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pipi.server.presence.PresenceRegistry
import pipi.server.presence.TurnCredentialMinter
import pipi.shared.discovery.HeartbeatRequest
import pipi.shared.discovery.HeartbeatResponse
import pipi.shared.discovery.IceServersResponse
import pipi.shared.discovery.PeerVisibility
import pipi.shared.discovery.SignalEnvelope
import pipi.shared.discovery.SignalKind

class SignalAndIceTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun signalIsDeliveredOnNextHeartbeat() = testApplication {
        val registry = PresenceRegistry()
        application { module(registry) }

        postHeartbeat(KEY_B)
        val offer = SignalEnvelope(
            fromPublicKey = KEY_A,
            toPublicKey = KEY_B,
            sessionId = "sess-1",
            kind = SignalKind.OFFER,
            sdp = "v=0",
        )
        val posted = client.post("/presence/signal") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(offer))
        }
        assertEquals(HttpStatusCode.Accepted, posted.status)

        val hb = postHeartbeat(KEY_B)
        assertEquals(HttpStatusCode.OK, hb.status)
        val body = json.decodeFromString<HeartbeatResponse>(hb.bodyAsText())
        assertEquals(1, body.pendingSignals.size)
        assertEquals(SignalKind.OFFER, body.pendingSignals.single().kind)
        assertEquals("v=0", body.pendingSignals.single().sdp)

        val hb2 = postHeartbeat(KEY_B)
        assertTrue(json.decodeFromString<HeartbeatResponse>(hb2.bodyAsText()).pendingSignals.isEmpty())
    }

    @Test
    fun iceEndpointMintsTurnCredentials() = testApplication {
        val now = Instant.parse("2026-11-16T00:00:00Z")
        val minter = TurnCredentialMinter(
            secret = "test-secret",
            iceUrls = listOf("stun:example.com:3478", "turn:example.com:3478?transport=udp"),
            clock = { now },
        )
        application { module(PresenceRegistry(), turnMinter = minter) }

        val response = client.get("/presence/ice")
        assertEquals(HttpStatusCode.OK, response.status)
        val ice = json.decodeFromString<IceServersResponse>(response.bodyAsText())
        assertEquals(2, ice.servers.size)
        assertEquals(listOf("stun:example.com:3478"), ice.servers[0].urls)
        assertEquals(listOf("turn:example.com:3478?transport=udp"), ice.servers[1].urls)
        assertEquals("${now.epochSecond + TurnCredentialMinter.DEFAULT_TTL_SECONDS}:pipi", ice.servers[1].username)
        assertTrue(!ice.servers[1].credential.isNullOrBlank())
    }

    private suspend fun io.ktor.server.testing.ApplicationTestBuilder.postHeartbeat(publicKey: String) =
        client.post("/presence/heartbeat") {
            contentType(ContentType.Application.Json)
            setBody(
                json.encodeToString(
                    HeartbeatRequest(
                        username = "peer",
                        ip = "203.0.113.10",
                        port = 4433,
                        publicKey = publicKey,
                        visibility = PeerVisibility.DISCOVERABLE,
                    ),
                ),
            )
        }

    private companion object {
        val KEY_A: String = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3))
        val KEY_B: String = Base64.getEncoder().encodeToString(byteArrayOf(4, 5, 6))
    }
}
