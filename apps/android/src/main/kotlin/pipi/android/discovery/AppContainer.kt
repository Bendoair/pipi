package pipi.android.discovery

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import pipi.android.chat.ChatStore
import pipi.android.crypto.KeystoreEncryptionService

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settingsStore = SettingsStore(appContext)
    val friendsStore = FriendsStore(appContext)
    val chatStore = ChatStore()
    val encryptionService = KeystoreEncryptionService(appContext)
    val identity = encryptionService.ensureDeviceIdentity()

    val presenceClient = PresenceClient(
        baseUrl = { settingsStore.settings.value.resolve().baseUrl },
    )

    val presenceSession = PresenceSession(
        scope = scope,
        settingsStore = settingsStore,
        identity = identity,
        client = presenceClient,
    )

    fun close() {
        presenceSession.stop()
        presenceClient.close()
        scope.cancel()
    }
}
