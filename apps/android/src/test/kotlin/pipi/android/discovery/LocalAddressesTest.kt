package pipi.android.discovery

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalAddressesTest {
    @Test
    fun blankServerHostUsesEmulatorDefault() {
        assertEquals(DiscoveryDefaults.SERVER_HOST, resolveServerHost(""))
        assertEquals(DiscoveryDefaults.SERVER_HOST, resolveServerHost("   "))
        assertEquals("192.168.1.10", resolveServerHost("192.168.1.10"))
    }

    @Test
    fun serverHostStripsAccidentalPort() {
        assertEquals("192.168.1.10", resolveServerHost("192.168.1.10:8080"))
        assertEquals("10.0.2.2", resolveServerHost("10.0.2.2:9000"))
    }

    @Test
    fun blankServerPortUsesDefault() {
        assertEquals(DiscoveryDefaults.SERVER_PORT, resolveServerPort(""))
        assertEquals(9000, resolveServerPort("9000"))
        assertEquals(9000, resolveServerPort("", embeddedPort = 9000))
        assertEquals(8080, resolveServerPort("8080", embeddedPort = 9000))
    }

    @Test
    fun blankPortUsesDefaultPeerPort() {
        assertEquals(DiscoveryDefaults.PEER_PORT, resolvePeerPort(""))
        assertEquals(DiscoveryDefaults.PEER_PORT, resolvePeerPort("not-a-number"))
        assertEquals(DiscoveryDefaults.PEER_PORT, resolvePeerPort("0"))
        assertEquals(9000, resolvePeerPort("9000"))
    }

    @Test
    fun discoveryBaseUrlUsesServerPort() {
        assertEquals(
            "http://10.0.2.2:8080",
            discoveryBaseUrl(""),
        )
        assertEquals(
            "http://192.168.0.5:9000",
            discoveryBaseUrl("192.168.0.5", 9000),
        )
    }

    @Test
    fun preferredClientIpWinsOverDetection() {
        assertEquals("203.0.113.9", resolveAdvertisedIp("203.0.113.9"))
    }
}
