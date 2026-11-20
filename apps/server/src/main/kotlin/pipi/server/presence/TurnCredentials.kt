package pipi.server.presence

import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import pipi.shared.discovery.IceServerConfig
import pipi.shared.discovery.IceServersResponse

/**
 * Coturn `use-auth-secret` / TURN REST credentials:
 * username = `${expiryUnix}:${userId}`, credential = Base64(HMAC-SHA1(secret, username)).
 */
class TurnCredentialMinter(
    private val secret: String,
    private val iceUrls: List<String>,
    private val ttlSeconds: Long = DEFAULT_TTL_SECONDS,
    private val clock: () -> Instant = Instant::now,
) {
    fun mint(userId: String = "pipi"): IceServersResponse {
        val urls = iceUrls.map { it.trim() }.filter { it.isNotEmpty() }
        if (urls.isEmpty() || secret.isBlank()) {
            return IceServersResponse(servers = emptyList())
        }
        val expiry = clock().epochSecond + ttlSeconds
        val username = "$expiry:$userId"
        val credential = hmacSha1Base64(secret, username)
        val stunOnly = urls.filter { it.startsWith("stun:", ignoreCase = true) }
        val turnUrls = urls.filter {
            it.startsWith("turn:", ignoreCase = true) || it.startsWith("turns:", ignoreCase = true)
        }
        val servers = buildList {
            if (stunOnly.isNotEmpty()) {
                add(IceServerConfig(urls = stunOnly))
            }
            if (turnUrls.isNotEmpty()) {
                add(
                    IceServerConfig(
                        urls = turnUrls,
                        username = username,
                        credential = credential,
                    ),
                )
            }
            // If URLs were neither stun nor turn prefix, still expose them with creds.
            val other = urls - stunOnly.toSet() - turnUrls.toSet()
            if (other.isNotEmpty()) {
                add(
                    IceServerConfig(
                        urls = other,
                        username = username,
                        credential = credential,
                    ),
                )
            }
        }
        return IceServersResponse(servers = servers)
    }

    companion object {
        const val DEFAULT_TTL_SECONDS: Long = 24 * 60 * 60

        fun fromEnv(
            secret: String? = System.getenv("PIPI_TURN_SECRET"),
            iceUrls: String? = System.getenv("PIPI_ICE_URLS"),
            clock: () -> Instant = Instant::now,
        ): TurnCredentialMinter {
            val urls = (iceUrls ?: "")
                .split(',', ' ', '\n', '\t')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            return TurnCredentialMinter(
                secret = secret.orEmpty(),
                iceUrls = urls,
                clock = clock,
            )
        }
    }
}

private fun hmacSha1Base64(secret: String, username: String): String {
    val mac = Mac.getInstance("HmacSHA1")
    mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA1"))
    val digest = mac.doFinal(username.toByteArray(StandardCharsets.UTF_8))
    return Base64.getEncoder().encodeToString(digest)
}
