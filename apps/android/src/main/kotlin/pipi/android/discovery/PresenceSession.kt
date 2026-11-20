package pipi.android.discovery

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import pipi.shared.crypto.DeviceIdentity
import pipi.shared.discovery.HeartbeatRequest
import pipi.shared.discovery.SignalEnvelope
import pipi.shared.discovery.publicKeyHash as hashPublicKey

data class PresenceHealth(
    val online: Boolean = false,
    val connecting: Boolean = false,
    val lastError: String? = null,
    val lastPingMs: Int? = null,
)

class PresenceSession(
    private val scope: CoroutineScope,
    private val settingsStore: SettingsStore,
    private val identity: DeviceIdentity,
    private val client: PresenceClient,
) {
    private val _health = MutableStateFlow(PresenceHealth())
    val health: StateFlow<PresenceHealth> = _health.asStateFlow()

    private val _incomingSignals = MutableSharedFlow<List<SignalEnvelope>>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val incomingSignals: SharedFlow<List<SignalEnvelope>> = _incomingSignals.asSharedFlow()

    val publicKeyBase64: String =
        Base64.getEncoder().encodeToString(identity.publicKey)

    val publicKeyHash: String = hashPublicKey(publicKeyBase64)

    private val retrySignal = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    private var loopJob: Job? = null

    fun start() {
        if (loopJob != null) return
        loopJob = scope.launch {
            settingsStore.settings.collectLatest { settings ->
                runHeartbeatLoop(settings.resolve())
            }
        }
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
    }

    /** Wake the loop to send a heartbeat immediately. */
    fun retryNow() {
        retrySignal.tryEmit(Unit)
    }

    fun shareToken(username: String = settingsStore.settings.value.username): String =
        "${username.trim()}#$publicKeyHash"

    private suspend fun CoroutineScope.runHeartbeatLoop(resolved: ResolvedDiscoverySettings) {
        while (isActive) {
            sendHeartbeat(resolved)
            withTimeoutOrNull(DiscoveryDefaults.HEARTBEAT_INTERVAL_MS) {
                retrySignal.first()
            }
        }
    }

    private suspend fun sendHeartbeat(resolved: ResolvedDiscoverySettings) {
        _health.value = _health.value.copy(connecting = true)
        val started = System.currentTimeMillis()
        try {
            val response = client.heartbeat(
                HeartbeatRequest(
                    username = resolved.username,
                    ip = resolved.clientIp,
                    port = resolved.peerPort,
                    publicKey = publicKeyBase64,
                    visibility = resolved.visibility,
                ),
            )
            if (response.pendingSignals.isNotEmpty()) {
                _incomingSignals.emit(response.pendingSignals)
            }
            val pingMs = (System.currentTimeMillis() - started).toInt()
            _health.value = PresenceHealth(
                online = true,
                connecting = false,
                lastError = null,
                lastPingMs = pingMs,
            )
        } catch (error: Exception) {
            _health.value = PresenceHealth(
                online = false,
                connecting = false,
                lastError = friendlyError(error, resolved.baseUrl),
                lastPingMs = null,
            )
        }
    }

    private fun friendlyError(error: Exception, baseUrl: String): String {
        val cause = generateSequence<Throwable>(error) { it.cause }.firstOrNull { throwable ->
            throwable is ConnectException ||
                throwable is SocketTimeoutException ||
                throwable is UnknownHostException
        } ?: error
        return when (cause) {
            is UnknownHostException -> "Server host unreachable ($baseUrl)"
            is ConnectException -> "Server unreachable ($baseUrl)"
            is SocketTimeoutException -> "Server timed out ($baseUrl)"
            is PresenceException -> cause.message ?: "Heartbeat rejected"
            else -> cause.message?.takeIf { it.isNotBlank() } ?: "Connection failed"
        }
    }
}
