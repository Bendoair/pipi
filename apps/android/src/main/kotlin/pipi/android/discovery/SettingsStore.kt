package pipi.android.discovery

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pipi.shared.discovery.PeerVisibility

data class DiscoverySettings(
    val username: String = DiscoveryDefaults.USERNAME,
    val preferredServerIp: String = "",
    val preferredServerPort: String = "",
    val preferredClientIp: String = "",
    val preferredPort: String = "",
    val visibility: PeerVisibility = PeerVisibility.DISCOVERABLE,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<DiscoverySettings> = _settings.asStateFlow()

    fun update(transform: (DiscoverySettings) -> DiscoverySettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putString(KEY_USERNAME, next.username)
            .putString(KEY_SERVER_IP, next.preferredServerIp)
            .putString(KEY_SERVER_PORT, next.preferredServerPort)
            .putString(KEY_CLIENT_IP, next.preferredClientIp)
            .putString(KEY_PORT, next.preferredPort)
            .putString(KEY_VISIBILITY, next.visibility.name)
            .apply()
        _settings.value = next
    }

    fun clear() {
        prefs.edit().clear().apply()
        _settings.value = DiscoverySettings()
    }

    private fun load(): DiscoverySettings {
        val visibilityName = prefs.getString(KEY_VISIBILITY, PeerVisibility.DISCOVERABLE.name)
        val visibility = runCatching { PeerVisibility.valueOf(visibilityName!!) }
            .getOrDefault(PeerVisibility.DISCOVERABLE)
        return DiscoverySettings(
            username = prefs.getString(KEY_USERNAME, DiscoveryDefaults.USERNAME)
                ?.ifBlank { DiscoveryDefaults.USERNAME }
                ?: DiscoveryDefaults.USERNAME,
            preferredServerIp = prefs.getString(KEY_SERVER_IP, "") ?: "",
            preferredServerPort = prefs.getString(KEY_SERVER_PORT, "") ?: "",
            preferredClientIp = prefs.getString(KEY_CLIENT_IP, "") ?: "",
            preferredPort = prefs.getString(KEY_PORT, "") ?: "",
            visibility = visibility,
        )
    }

    companion object {
        private const val PREFS_NAME = "pipi.discovery.settings"
        private const val KEY_USERNAME = "username"
        private const val KEY_SERVER_IP = "server_ip"
        private const val KEY_SERVER_PORT = "server_port"
        private const val KEY_CLIENT_IP = "client_ip"
        private const val KEY_PORT = "port"
        private const val KEY_VISIBILITY = "visibility"
    }
}

data class ResolvedDiscoverySettings(
    val username: String,
    val serverHost: String,
    val serverPort: Int,
    val clientIp: String,
    val peerPort: Int,
    val visibility: PeerVisibility,
    val baseUrl: String,
)

fun DiscoverySettings.resolve(): ResolvedDiscoverySettings {
    val parsed = parseServerAddress(preferredServerIp)
    val serverPort = resolveServerPort(preferredServerPort, parsed.embeddedPort)
    return ResolvedDiscoverySettings(
        username = username.trim().ifEmpty { DiscoveryDefaults.USERNAME },
        serverHost = parsed.host,
        serverPort = serverPort,
        clientIp = resolveAdvertisedIp(preferredClientIp),
        peerPort = resolvePeerPort(preferredPort),
        visibility = visibility,
        baseUrl = discoveryBaseUrl(parsed.host, serverPort),
    )
}
