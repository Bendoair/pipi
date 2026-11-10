package pipi.android.discovery

import android.content.Context
import java.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pipi.shared.crypto.EncryptionService
import pipi.shared.messaging.WireMessage
import pipi.shared.messaging.toCipherPayload
import pipi.shared.messaging.wireMessage

data class StoredFriend(
    val publicKey: String,
    val username: String,
)

@Serializable
private data class FriendsBlob(
    val friends: List<StoredFriendDto> = emptyList(),
)

@Serializable
private data class StoredFriendDto(
    val publicKey: String,
    val username: String,
)

class FriendsStore(
    context: Context,
    private val encryptionService: EncryptionService? = null,
    private val selfPublicKey: ByteArray? = null,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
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

    fun remove(publicKey: String) {
        val key = publicKey.trim()
        if (key.isEmpty()) return
        val next = _friends.value.filterNot { it.publicKey == key }
        if (next.size == _friends.value.size) return
        persist(next)
    }

    fun clear() {
        prefs.edit().clear().apply()
        _friends.value = emptyList()
    }

    private fun persist(friends: List<StoredFriend>) {
        val crypto = encryptionService
        val publicKey = selfPublicKey
        if (crypto != null && publicKey != null) {
            val blob = FriendsBlob(
                friends = friends.map { StoredFriendDto(it.publicKey, it.username) },
            )
            val plaintext = json.encodeToString(blob).encodeToByteArray()
            val payload = crypto.encrypt(plaintext, publicKey)
            val wire = wireMessage(
                id = "friends",
                senderPublicKeyBase64 = Base64.getEncoder().encodeToString(publicKey),
                payload = payload,
                sentAtEpochMs = 0L,
            )
            prefs.edit()
                .remove(KEY_FRIENDS_PLAIN)
                .putString(KEY_FRIENDS_ENCRYPTED, json.encodeToString(wire))
                .apply()
        } else {
            val encoded = friends.joinToString("\n") { friend ->
                "${friend.publicKey}\t${friend.username.replace('\t', ' ').replace('\n', ' ')}"
            }
            prefs.edit().putString(KEY_FRIENDS_PLAIN, encoded).apply()
        }
        _friends.value = friends
    }

    private fun load(): List<StoredFriend> {
        val crypto = encryptionService
        val encrypted = prefs.getString(KEY_FRIENDS_ENCRYPTED, null)
        if (crypto != null && !encrypted.isNullOrBlank()) {
            return try {
                val wire = json.decodeFromString(WireMessage.serializer(), encrypted)
                val plaintext = crypto.decrypt(wire.toCipherPayload()).decodeToString()
                val blob = json.decodeFromString(FriendsBlob.serializer(), plaintext)
                blob.friends
                    .map { StoredFriend(it.publicKey, it.username.ifEmpty { "friend" }) }
                    .sortedBy { it.username.lowercase() }
            } catch (_: Exception) {
                emptyList()
            }
        }
        val legacy = loadPlain()
        if (legacy.isNotEmpty() && crypto != null && selfPublicKey != null) {
            persist(legacy)
        }
        return legacy
    }

    private fun loadPlain(): List<StoredFriend> {
        val raw = prefs.getString(KEY_FRIENDS_PLAIN, "") ?: return emptyList()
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
        private const val KEY_FRIENDS_PLAIN = "friends"
        private const val KEY_FRIENDS_ENCRYPTED = "friends.encrypted"
    }
}
