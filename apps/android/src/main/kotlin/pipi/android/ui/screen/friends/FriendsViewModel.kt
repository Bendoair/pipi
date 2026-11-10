package pipi.android.ui.screen.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pipi.android.discovery.DiscoveryDefaults
import pipi.android.discovery.FriendsStore
import pipi.android.discovery.PresenceClient
import pipi.android.discovery.StoredFriend
import pipi.shared.discovery.PeerPresence

class FriendsViewModel(
    private val presenceClient: PresenceClient,
    private val friendsStore: FriendsStore,
    private val selfPublicKey: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FriendsUiState())
    val uiState: StateFlow<FriendsUiState> = _uiState.asStateFlow()

    private var liveByKey: Map<String, PeerPresence> = emptyMap()
    private var discoverPeers: List<PeerPresence> = emptyList()
    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            friendsStore.friends.collect {
                publishLists()
            }
        }
        refreshJob = viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(DiscoveryDefaults.HEARTBEAT_INTERVAL_MS)
            }
        }
    }

    fun selectTab(tab: FriendsTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        refresh()
    }

    fun onFriendsQueryChange(query: String) {
        _uiState.update { it.copy(friendsQuery = query) }
        publishLists()
    }

    fun onDiscoverQueryChange(query: String) {
        _uiState.update { it.copy(discoverQuery = query) }
        publishLists()
    }

    fun onDirectAddTokenChange(token: String) {
        _uiState.update { it.copy(directAddToken = token, directAddError = null) }
    }

    fun onDirectAddConfirm() {
        val token = _uiState.value.directAddToken.trim()
        if (token.isEmpty() || !token.contains('#')) {
            _uiState.update { it.copy(directAddError = "Use username#publicKeyHash") }
            return
        }
        viewModelScope.launch {
            try {
                val peer = presenceClient.direct(token).firstOrNull()
                    ?: throw IllegalStateException("peer not found")
                friendsStore.upsert(peer.publicKey, peer.username)
                _uiState.update {
                    it.copy(directAddToken = "", directAddError = null)
                }
                refresh()
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(directAddError = error.message ?: "direct add failed")
                }
            }
        }
    }

    fun usernameFor(userId: String): String =
        friendsStore.friends.value.firstOrNull { it.publicKey == userId }?.username
            ?: discoverPeers.firstOrNull { it.publicKey == userId }?.username
            ?: liveByKey[userId]?.username
            ?: "friend"

    fun isPeerOnline(userId: String): Boolean = liveByKey.containsKey(userId)

    fun onAddUser(userId: String) {
        val peer = discoverPeers.firstOrNull { it.publicKey == userId } ?: return
        friendsStore.upsert(peer.publicKey, peer.username)
    }

    fun onRemoveFriend(userId: String) {
        friendsStore.remove(userId)
    }

    fun dismissDirectAddError() {
        _uiState.update { it.copy(directAddError = null) }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            try {
                val stored = friendsStore.friends.value
                liveByKey = if (stored.isNotEmpty()) {
                    presenceClient.query(stored.map { it.publicKey })
                        .associateBy { it.publicKey }
                } else {
                    emptyMap()
                }
                discoverPeers = presenceClient.directory()
                    .filterNot { it.publicKey == selfPublicKey }
                liveByKey.values.forEach { peer ->
                    friendsStore.upsert(peer.publicKey, peer.username)
                }
                _uiState.update { it.copy(isRefreshing = false) }
                publishLists()
            } catch (_: Exception) {
                liveByKey = emptyMap()
                _uiState.update { it.copy(isRefreshing = false) }
                publishLists()
            }
        }
    }

    private fun publishLists() {
        val stored = friendsStore.friends.value
        val friendsQuery = _uiState.value.friendsQuery
        val discoverQuery = _uiState.value.discoverQuery
        _uiState.update { state ->
            state.copy(
                friends = filterFriends(mergeFriends(stored, liveByKey), friendsQuery),
                discover = filterDiscover(
                    discoverPeers.map { peer ->
                        DiscoverRow(
                            id = peer.publicKey,
                            username = peer.username,
                            available = true,
                        )
                    },
                    discoverQuery,
                ),
            )
        }
    }

    private fun mergeFriends(
        storedFriends: List<StoredFriend>,
        live: Map<String, PeerPresence>,
    ): List<FriendRow> =
        storedFriends.map { friend ->
            val online = live[friend.publicKey]
            FriendRow(
                id = friend.publicKey,
                username = online?.username ?: friend.username,
                available = online != null,
            )
        }

    private fun filterFriends(rows: List<FriendRow>, query: String): List<FriendRow> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return rows
        return rows.filter { it.username.lowercase().contains(needle) }
    }

    private fun filterDiscover(rows: List<DiscoverRow>, query: String): List<DiscoverRow> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return rows
        return rows.filter { it.username.lowercase().contains(needle) }
    }

    override fun onCleared() {
        refreshJob?.cancel()
        super.onCleared()
    }
}
