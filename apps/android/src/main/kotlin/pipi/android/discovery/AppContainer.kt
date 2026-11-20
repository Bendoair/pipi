package pipi.android.discovery

import android.content.Context
import java.io.File
import java.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import pipi.android.chat.ChatPersistence
import pipi.android.chat.ChatStore
import pipi.android.crypto.KeystoreEncryptionService
import pipi.android.p2p.MessagingService
import pipi.android.p2p.WebRtcSessionManager

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settingsStore = SettingsStore(appContext)
    val encryptionService = KeystoreEncryptionService(appContext)
    val identity = encryptionService.ensureDeviceIdentity()

    val friendsStore = FriendsStore(
        context = appContext,
        encryptionService = encryptionService,
        selfPublicKey = identity.publicKey,
    )

    private val chatPersistence = ChatPersistence(
        file = File(appContext.filesDir, "chat/sessions.json.enc"),
        encryptionService = encryptionService,
        selfPublicKey = identity.publicKey,
    )
    val chatStore = ChatStore(persistence = chatPersistence)

    val presenceClient = PresenceClient(
        baseUrl = { settingsStore.settings.value.resolve().baseUrl },
    )

    val presenceSession = PresenceSession(
        scope = scope,
        settingsStore = settingsStore,
        identity = identity,
        client = presenceClient,
    )

    private val peerSessionManager = WebRtcSessionManager(
        appContext = appContext,
        scope = scope,
        selfPublicKeyBase64 = Base64.getEncoder().encodeToString(identity.publicKey),
        presenceClient = presenceClient,
        incomingSignals = presenceSession.incomingSignals,
    )

    val messagingService = MessagingService(
        scope = scope,
        encryptionService = encryptionService,
        identity = identity,
        chatStore = chatStore,
        presenceClient = presenceClient,
        peers = peerSessionManager,
    )

    fun close() {
        messagingService.stop()
        presenceSession.stop()
        presenceClient.close()
        scope.cancel()
    }
}
