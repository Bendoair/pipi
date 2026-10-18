package pipi.android.discovery

import java.net.Inet4Address
import java.net.NetworkInterface

/** First non-loopback IPv4 address, or null when none is available. */
fun detectLocalIpv4(): String? {
    val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return null
    for (networkInterface in interfaces) {
        if (!networkInterface.isUp || networkInterface.isLoopback) continue
        for (address in networkInterface.inetAddresses) {
            if (address is Inet4Address && !address.isLoopbackAddress) {
                return address.hostAddress
            }
        }
    }
    return null
}

data class ParsedServerAddress(
    val host: String,
    /** Port embedded as `host:port`, if present. */
    val embeddedPort: Int? = null,
)

fun parseServerAddress(preferred: String): ParsedServerAddress {
    val trimmed = preferred.trim().ifEmpty {
        return ParsedServerAddress(DiscoveryDefaults.SERVER_HOST)
    }
    val colon = trimmed.lastIndexOf(':')
    if (colon > 0) {
        val maybePort = trimmed.substring(colon + 1)
        val port = maybePort.toIntOrNull()?.takeIf { it in 1..65535 }
        if (port != null) {
            val host = trimmed.substring(0, colon).ifEmpty { DiscoveryDefaults.SERVER_HOST }
            return ParsedServerAddress(host = host, embeddedPort = port)
        }
    }
    return ParsedServerAddress(host = trimmed)
}

fun resolveServerHost(preferred: String): String = parseServerAddress(preferred).host

fun resolveServerPort(preferred: String, embeddedPort: Int? = null): Int {
    val trimmed = preferred.trim()
    if (trimmed.isNotEmpty()) {
        return trimmed.toIntOrNull()?.takeIf { it in 1..65535 } ?: DiscoveryDefaults.SERVER_PORT
    }
    return embeddedPort ?: DiscoveryDefaults.SERVER_PORT
}

fun resolveAdvertisedIp(preferred: String): String =
    preferred.trim().ifEmpty { detectLocalIpv4() ?: "127.0.0.1" }

fun resolvePeerPort(preferred: String): Int {
    val trimmed = preferred.trim()
    if (trimmed.isEmpty()) return DiscoveryDefaults.PEER_PORT
    return trimmed.toIntOrNull()?.takeIf { it in 1..65535 } ?: DiscoveryDefaults.PEER_PORT
}

fun discoveryBaseUrl(serverHost: String, serverPort: Int = DiscoveryDefaults.SERVER_PORT): String =
    "http://${resolveServerHost(serverHost)}:$serverPort"
