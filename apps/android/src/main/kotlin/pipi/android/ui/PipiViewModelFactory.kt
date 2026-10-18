package pipi.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import pipi.android.crypto.KeystoreEncryptionService
import pipi.android.discovery.AppContainer
import pipi.android.ui.screen.friends.FriendsViewModel
import pipi.android.ui.screen.settings.SettingsViewModel

class PipiViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        when {
            modelClass.isAssignableFrom(FriendsViewModel::class.java) ->
                FriendsViewModel(
                    presenceClient = container.presenceClient,
                    friendsStore = container.friendsStore,
                    selfPublicKey = container.presenceSession.publicKeyBase64,
                ) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(
                    appContext = container.appContext,
                    settingsStore = container.settingsStore,
                    friendsStore = container.friendsStore,
                    presenceSession = container.presenceSession,
                    encryptionService = container.encryptionService,
                    publicKeyHash = container.presenceSession.publicKeyHash,
                ) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
}
