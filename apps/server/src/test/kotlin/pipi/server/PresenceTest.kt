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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pipi.dashboard.api.DashboardSnapshot
import pipi.server.presence.PresenceRegistry
import pipi.shared.discovery.DirectAddRequest
import pipi.shared.discovery.HeartbeatRequest
import pipi.shared.discovery.PeerVisibility
import pipi.shared.discovery.PresencePeersResponse
import pipi.shared.discovery.PresenceQueryRequest
import pipi.shared.discovery.publicKeyHash

class PresenceTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun heartbeatCreatesAndUpdatesByPublicKey() = testApplication {
        val now = Instant.parse("2026-10-06T00:00:00Z")
        val registry = PresenceRegistry(clock = { now })
        application { module(registry) }

        val created = postHeartbeat(heartbeat(username = "ada", ip = "203.0.113.10", port = 4433))
        assertEquals(HttpStatusCode.OK, created.status)
        val createdPeer = json.decodeFromString<pipi.shared.discovery.PeerPresence>(created.bodyAsText())
        assertEquals("ada", createdPeer.username)
        assertEquals("2026-10-06T00:00:00Z", createdPeer.lastSeenAt)
        assertFalse(created.bodyAsText().contains("publicKeyHash"))
        assertEquals(KEY_A, createdPeer.publicKey)

        val updated = postHeartbeat(
            heartbeat(username = "ada-renamed", ip = "203.0.113.11", port = 4434),
        )
        assertEquals(HttpStatusCode.OK, updated.status)
        val peers = query(listOf(KEY_A))
        assertEquals(1, peers.size)
        assertEquals("ada-renamed", peers.single().username)
        assertEquals("203.0.113.11", peers.single().ip)
        assertEquals(4434, peers.single().port)
    }

    @Test
    fun peersMayShareAUsername() = testApplication {
        val registry = PresenceRegistry()
        application { module(registry) }

        postHeartbeat(heartbeat(publicKey = KEY_A, username = "ada"))
        postHeartbeat(heartbeat(publicKey = KEY_B, username = "ada"))

        val peers = query(listOf(KEY_A, KEY_B))
        assertEquals(setOf(KEY_A, KEY_B), peers.map { it.publicKey }.toSet())
        assertEquals(setOf("ada"), peers.map { it.username }.toSet())

        val direct = direct("ada#${publicKeyHash(KEY_B)}")
        assertEquals(HttpStatusCode.OK, direct.status)
        val matched = json.decodeFromString<PresencePeersResponse>(direct.bodyAsText()).peers
        assertEquals(KEY_B, matched.single().publicKey)
    }

    @Test
    fun queryFindsPrivatePeerByPublicKey() = testApplication {
        application { module(PresenceRegistry()) }

        postHeartbeat(heartbeat(visibility = PeerVisibility.PRIVATE))
        val byKey = query(listOf(KEY_A))
        assertEquals(PeerVisibility.PRIVATE, byKey.single().visibility)
        assertEquals(KEY_A, byKey.single().publicKey)
    }

    @Test
    fun directoryListsDiscoverablePeersOnly() = testApplication {
        application { module(PresenceRegistry()) }

        postHeartbeat(
            heartbeat(
                publicKey = KEY_A,
                username = "ada",
                visibility = PeerVisibility.DISCOVERABLE,
            ),
        )
        postHeartbeat(
            heartbeat(
                publicKey = KEY_B,
                username = "ben",
                visibility = PeerVisibility.PRIVATE,
            ),
        )

        val response = client.get("/presence/directory")
        assertEquals(HttpStatusCode.OK, response.status)
        val peers = json.decodeFromString<PresencePeersResponse>(response.bodyAsText()).peers
        assertEquals(listOf(KEY_A), peers.map { it.publicKey })
        assertEquals("ada", peers.single().username)
    }

    @Test
    fun directAddFindsDiscoverableAndPrivatePeers() = testApplication {
        application { module(PresenceRegistry()) }

        postHeartbeat(
            heartbeat(
                publicKey = KEY_A,
                username = "ada",
                visibility = PeerVisibility.DISCOVERABLE,
            ),
        )
        postHeartbeat(
            heartbeat(
                publicKey = KEY_B,
                username = "ben",
                visibility = PeerVisibility.PRIVATE,
            ),
        )

        val discoverable = direct("ada#${publicKeyHash(KEY_A)}")
        assertEquals(HttpStatusCode.OK, discoverable.status)
        assertEquals(
            KEY_A,
            json.decodeFromString<PresencePeersResponse>(discoverable.bodyAsText()).peers.single().publicKey,
        )

        val privatePeer = direct("ben#${publicKeyHash(KEY_B).uppercase()}")
        assertEquals(HttpStatusCode.OK, privatePeer.status)
        assertEquals(
            PeerVisibility.PRIVATE,
            json.decodeFromString<PresencePeersResponse>(privatePeer.bodyAsText()).peers.single().visibility,
        )
    }

    @Test
    fun directAddRejectsMalformedAndStaleTokens() = testApplication {
        var now = Instant.parse("2026-10-06T00:00:00Z")
        application { module(PresenceRegistry(clock = { now })) }

        postHeartbeat(heartbeat())
        assertEquals(HttpStatusCode.NotFound, direct("ada").status)
        assertEquals(HttpStatusCode.NotFound, direct("ada#").status)
        assertEquals(HttpStatusCode.NotFound, direct("#${publicKeyHash(KEY_A)}").status)
        assertEquals(HttpStatusCode.NotFound, direct("ada#${publicKeyHash(KEY_A)}#extra").status)

        now = now.plusSeconds(60).plusMillis(1)
        assertEquals(HttpStatusCode.NotFound, direct("ada#${publicKeyHash(KEY_A)}").status)
    }

    @Test
    fun peerRemainsAtSixtySecondsAndIsEvictedAfter() = testApplication {
        var now = Instant.parse("2026-10-06T00:00:00Z")
        val startedAt = now
        val registry = PresenceRegistry(clock = { now })
        application { module(registry, startedAt) }

        postHeartbeat(heartbeat())
        now = now.plusSeconds(60)
        assertEquals(1, query(listOf(KEY_A)).size)

        now = now.plusMillis(1)
        assertEquals(emptyList(), query(listOf(KEY_A)))
        val dashboard = json.decodeFromString<DashboardSnapshot>(
            client.get("/api/dashboard").bodyAsText(),
        )
        assertTrue(dashboard.peers.none { it.username == "ada" })
        assertEquals(1, dashboard.peersEvicted)
        assertEquals(0, dashboard.livePeers)
        assertTrue(dashboard.peers.isEmpty())
    }

    @Test
    fun dashboardShowsLivePeerAndLastSeen() = testApplication {
        val now = Instant.parse("2026-10-06T03:04:05Z")
        application { module(PresenceRegistry(clock = { now }), startedAt = now) }

        postHeartbeat(heartbeat(username = "ada", ip = "198.51.100.8", port = 4242))
        val dashboard = json.decodeFromString<DashboardSnapshot>(
            client.get("/api/dashboard").bodyAsText(),
        )
        assertEquals(1, dashboard.livePeers)
        assertEquals(1, dashboard.heartbeatsAccepted)
        val peer = dashboard.peers.single()
        assertEquals("ada", peer.username)
        assertEquals("198.51.100.8", peer.ip)
        assertEquals(4242, peer.port)
        assertEquals("2026-10-06T03:04:05Z", peer.lastSeenAt)
    }

    @Test
    fun dashboardShellIsServedAtRoot() = testApplication {
        application { module(PresenceRegistry()) }
        val shell = client.get("/").bodyAsText()
        assertTrue(shell.contains("dashboard.js") || shell.contains("<!DOCTYPE html>"), shell)
    }

    @Test
    fun invalidHeartbeatAndEmptyQueryAreRejected() = testApplication {
        application { module(PresenceRegistry()) }

        val blankName = postHeartbeat(heartbeat(username = " "))
        assertEquals(HttpStatusCode.BadRequest, blankName.status)

        val badKey = postHeartbeat(heartbeat(publicKey = "not-base64"))
        assertEquals(HttpStatusCode.BadRequest, badKey.status)

        val badPort = postHeartbeat(heartbeat(port = 0))
        assertEquals(HttpStatusCode.BadRequest, badPort.status)

        val emptyQuery = client.post("/presence/query") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(PresenceQueryRequest()))
        }
        assertEquals(HttpStatusCode.BadRequest, emptyQuery.status)

        val tooMany = client.post("/presence/query") {
            contentType(ContentType.Application.Json)
            setBody(
                json.encodeToString(
                    PresenceQueryRequest(publicKeys = List(101) { KEY_A }),
                ),
            )
        }
        assertEquals(HttpStatusCode.BadRequest, tooMany.status)

        val garbage = client.post("/presence/heartbeat") {
            contentType(ContentType.Application.Json)
            setBody("{")
        }
        assertEquals(HttpStatusCode.BadRequest, garbage.status)
    }

    private fun heartbeat(
        username: String = "ada",
        ip: String = "203.0.113.10",
        port: Int = 4433,
        publicKey: String = KEY_A,
        visibility: PeerVisibility = PeerVisibility.DISCOVERABLE,
    ) = HeartbeatRequest(
        username = username,
        ip = ip,
        port = port,
        publicKey = publicKey,
        visibility = visibility,
    )

    private suspend fun io.ktor.server.testing.ApplicationTestBuilder.postHeartbeat(
        request: HeartbeatRequest,
    ) = client.post("/presence/heartbeat") {
        contentType(ContentType.Application.Json)
        setBody(json.encodeToString(request))
    }

    private suspend fun io.ktor.server.testing.ApplicationTestBuilder.query(
        publicKeys: List<String> = emptyList(),
    ): List<pipi.shared.discovery.PeerPresence> {
        val response = client.post("/presence/query") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(PresenceQueryRequest(publicKeys)))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        return json.decodeFromString<PresencePeersResponse>(response.bodyAsText()).peers
    }

    private suspend fun io.ktor.server.testing.ApplicationTestBuilder.direct(token: String) =
        client.post("/presence/direct") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(DirectAddRequest(token)))
        }

    private companion object {
        val KEY_A: String = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3))
        val KEY_B: String = Base64.getEncoder().encodeToString(byteArrayOf(4, 5, 6))
    }
}
