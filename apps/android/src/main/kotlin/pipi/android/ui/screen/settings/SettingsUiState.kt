package pipi.android.ui.screen.settings

import pipi.shared.discovery.PeerVisibility

data class SettingsUiState(
    val username: String = "",
    val preferredServerIp: String = "",
    val preferredServerPort: String = "",
    val preferredClientIp: String = "",
    val preferredPort: String = "",
    val resolvedServerIp: String = "",
    val resolvedServerPort: String = "",
    val resolvedClientIp: String = "",
    val resolvedPort: String = "",
    val visibility: PeerVisibility = PeerVisibility.DISCOVERABLE,
    val publicKeyHash: String = "",
    val publicKeyHashShort: String = "",
    val shareToken: String = "",
    val connectionError: String? = null,
    val connectionOnline: Boolean = false,
    val connectionConnecting: Boolean = false,
    val showNukeConfirm: Boolean = false,
)
