package pipi.android.discovery

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StoredFriend(
    val publicKey: String,
    val username: String,
)

class FriendsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _friends = MutableStateFlow(load())
    val friends: StateFlow<List<StoredFriend>> = _friends.asStateFlow()

    fun upsert(publicKey: String, username: String) {
        val key = publicKey.trim()
        if (key.isEmpty()) return
        val name = username.trim().ifEmpty { "friend" }
        val current = _friends.value
        val existing = current.firstOrNull { it.publicKey == key }
        if (existing?.username == name) return
        val next = current
            .filterNot { it.publicKey == key }
            .plus(StoredFriend(publicKey = key, username = name))
            .sortedBy { it.username.lowercase() }
        persist(next)
    }

    fun clear() {
        prefs.edit().clear().apply()
        _friends.value = emptyList()
    }

    private fun persist(friends: List<StoredFriend>) {
        val encoded = friends.joinToString("\n") { friend ->
            "${friend.publicKey}\t${friend.username.replace('\t', ' ').replace('\n', ' ')}"
        }
        prefs.edit().putString(KEY_FRIENDS, encoded).apply()
        _friends.value = friends
    }

    private fun load(): List<StoredFriend> {
        val raw = prefs.getString(KEY_FRIENDS, "") ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t', limit = 2)
                if (parts.size != 2) return@mapNotNull null
                val publicKey = parts[0].trim()
                val username = parts[1].trim()
                if (publicKey.isEmpty()) return@mapNotNull null
                StoredFriend(publicKey = publicKey, username = username.ifEmpty { "friend" })
            }
            .toList()
            .sortedBy { it.username.lowercase() }
    }

    companion object {
        private const val PREFS_NAME = "pipi.discovery.friends"
        private const val KEY_FRIENDS = "friends"
    }
}
