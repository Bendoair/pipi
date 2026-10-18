package pipi.android.ui.screen.settings

import android.content.Context
import android.content.Intent
import android.os.Process
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pipi.android.crypto.KeystoreEncryptionService
import pipi.android.discovery.DiscoveryDefaults
import pipi.android.discovery.DiscoverySettings
import pipi.android.discovery.FriendsStore
import pipi.android.discovery.PresenceSession
import pipi.android.discovery.SettingsStore
import pipi.android.discovery.resolve
import pipi.android.service.PipiCommunicationService
import pipi.android.ui.common.shortenPublicKeyHash
import pipi.shared.discovery.PeerVisibility

class SettingsViewModel(
    private val appContext: Context,
    private val settingsStore: SettingsStore,
    private val friendsStore: FriendsStore,
    private val presenceSession: PresenceSession,
    private val encryptionService: KeystoreEncryptionService,
    private val publicKeyHash: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            publicKeyHash = publicKeyHash,
            publicKeyHashShort = shortenPublicKeyHash(publicKeyHash),
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var persistJob: Job? = null

    init {
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                val resolved = settings.resolve()
                _uiState.update { state ->
                    state.copy(
                        username = settings.username,
                        preferredServerIp = settings.preferredServerIp,
                        preferredServerPort = settings.preferredServerPort,
                        preferredClientIp = settings.preferredClientIp,
                        preferredPort = settings.preferredPort,
                        resolvedServerIp = resolved.serverHost,
                        resolvedServerPort = resolved.serverPort.toString(),
                        resolvedClientIp = resolved.clientIp,
                        resolvedPort = resolved.peerPort.toString(),
                        visibility = settings.visibility,
                        publicKeyHash = publicKeyHash,
                        publicKeyHashShort = shortenPublicKeyHash(publicKeyHash),
                        shareToken = "${settings.username}#$publicKeyHash",
                    )
                }
            }
        }
        viewModelScope.launch {
            presenceSession.health.collect { health ->
                _uiState.update { state ->
                    state.copy(
                        connectionError = health.lastError,
                        connectionOnline = health.online,
                        connectionConnecting = health.connecting,
                    )
                }
            }
        }
    }

    fun onUsernameChange(value: String) {
        if (value.contains('#')) return
        _uiState.update { it.copy(username = value) }
        schedulePersist {
            it.copy(username = value.trim().ifEmpty { DiscoveryDefaults.USERNAME })
        }
    }

    fun onServerIpChange(value: String) {
        _uiState.update { it.copy(preferredServerIp = value) }
        schedulePersist { it.copy(preferredServerIp = value.trim()) }
    }

    fun onServerPortChange(value: String) {
        _uiState.update { it.copy(preferredServerPort = value) }
        schedulePersist { it.copy(preferredServerPort = value.trim()) }
    }

    fun onClientIpChange(value: String) {
        _uiState.update { it.copy(preferredClientIp = value) }
        schedulePersist { it.copy(preferredClientIp = value.trim()) }
    }

    fun onPortChange(value: String) {
        _uiState.update { it.copy(preferredPort = value) }
        schedulePersist { it.copy(preferredPort = value.trim()) }
    }

    fun onVisibilityChange(visibility: PeerVisibility) {
        _uiState.update { it.copy(visibility = visibility) }
        settingsStore.update { it.copy(visibility = visibility) }
        presenceSession.retryNow()
    }

    fun onConnectionRefresh() {
        presenceSession.retryNow()
    }

    fun onNukeClick() {
        _uiState.update { it.copy(showNukeConfirm = true) }
    }

    fun onNukeDismiss() {
        _uiState.update { it.copy(showNukeConfirm = false) }
    }

    fun onNukeConfirm() {
        persistJob?.cancel()
        settingsStore.clear()
        friendsStore.clear()
        presenceSession.stop()
        appContext.stopService(Intent(appContext, PipiCommunicationService::class.java))
        encryptionService.wipeDeviceIdentity()
        _uiState.update { it.copy(showNukeConfirm = false) }
        // Identity is cached in-process; exit so the next launch regenerates a new keypair.
        Process.killProcess(Process.myPid())
    }

    private fun schedulePersist(transform: (DiscoverySettings) -> DiscoverySettings) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(PERSIST_DEBOUNCE_MS)
            settingsStore.update(transform)
        }
    }

    companion object {
        private const val PERSIST_DEBOUNCE_MS = 400L
    }
}
