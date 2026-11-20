package pipi.server

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import pipi.server.presence.TurnCredentialMinter

class TurnCredentialMinterTest {
    @Test
    fun emptyConfigYieldsNoServers() {
        val minter = TurnCredentialMinter(secret = "", iceUrls = emptyList())
        assertTrue(minter.mint().servers.isEmpty())
    }

    @Test
    fun usernameIsExpiryColonUser() {
        val now = Instant.parse("2026-11-16T12:00:00Z")
        val minter = TurnCredentialMinter(
            secret = "s3cret",
            iceUrls = listOf("turn:turn.example:3478"),
            ttlSeconds = 3600,
            clock = { now },
        )
        val server = minter.mint(userId = "alice").servers.single()
        assertEquals("${now.epochSecond + 3600}:alice", server.username)
        assertTrue(!server.credential.isNullOrBlank())
    }
}
