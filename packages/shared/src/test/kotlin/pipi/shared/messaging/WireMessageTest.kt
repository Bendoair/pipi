package pipi.shared.messaging

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pipi.shared.crypto.Ecies

class WireMessageTest {
    @Test
    fun roundTripThroughJsonAndCipherPayload() {
        val recipient = Ecies.generateEphemeralKeyPair()
        val plaintext = "wire me".encodeToByteArray()
        val payload = Ecies.encrypt(plaintext, recipient.public.encoded)
        val message = wireMessage(
            id = "msg-1",
            senderPublicKeyBase64 = "c2VuZGVy",
            payload = payload,
            sentAtEpochMs = 42L,
        )

        val json = Json.encodeToString(message)
        val decoded = Json.decodeFromString<WireMessage>(json)
        assertEquals(message, decoded)

        val recoveredPayload = decoded.toCipherPayload()
        assertContentEquals(payload.nonce, recoveredPayload.nonce)
        assertContentEquals(payload.ciphertext, recoveredPayload.ciphertext)
        assertContentEquals(payload.ephemeralPublicKey, recoveredPayload.ephemeralPublicKey)
        assertContentEquals(plaintext, Ecies.decrypt(recoveredPayload, recipient.private))
    }
}
