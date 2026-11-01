package pipi.android.discovery

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import pipi.shared.crypto.SoftEncryptionService

class FriendsStoreEncryptedTest {
    @Test
    fun friendsBlobEncryptDecryptRoundTrip() {
        val crypto = SoftEncryptionService()
        val json = Json { ignoreUnknownKeys = true }
        val blob = FriendsBlob(
            friends = listOf(
                StoredFriendDto(publicKey = "abc", username = "ada"),
                StoredFriendDto(publicKey = "def", username = "ben"),
            ),
        )
        val plaintext = json.encodeToString(FriendsBlob.serializer(), blob).encodeToByteArray()
        val payload = crypto.encrypt(plaintext, crypto.publicKey)
        val decoded = json.decodeFromString(
            FriendsBlob.serializer(),
            crypto.decrypt(payload).decodeToString(),
        )
        assertEquals(
            listOf("ada", "ben"),
            decoded.friends.map { it.username },
        )
    }

    @Serializable
    private data class FriendsBlob(val friends: List<StoredFriendDto> = emptyList())

    @Serializable
    private data class StoredFriendDto(val publicKey: String, val username: String)
}
