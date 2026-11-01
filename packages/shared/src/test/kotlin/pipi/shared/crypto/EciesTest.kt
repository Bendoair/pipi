package pipi.shared.crypto

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EciesTest {
    @Test
    fun encryptDecryptRoundTrip() {
        val recipient = Ecies.generateEphemeralKeyPair()
        val plaintext = "hello pipi".encodeToByteArray()

        val payload = Ecies.encrypt(plaintext, recipient.public.encoded)
        assertEquals(ALGORITHM_ECDH_P256_AES_256_GCM, payload.algorithm)

        val recovered = Ecies.decrypt(payload, recipient.private)
        assertContentEquals(plaintext, recovered)
    }

    @Test
    fun wrongPrivateKeyFails() {
        val recipient = Ecies.generateEphemeralKeyPair()
        val other = Ecies.generateEphemeralKeyPair()
        val payload = Ecies.encrypt("secret".encodeToByteArray(), recipient.public.encoded)

        assertFailsWith<Exception> {
            Ecies.decrypt(payload, other.private)
        }
    }

    @Test
    fun cipherPayloadEqualityUsesBytes() {
        val recipient = Ecies.generateEphemeralKeyPair()
        val payload = Ecies.encrypt(byteArrayOf(1, 2, 3), recipient.public.encoded)
        val copy = CipherPayload(
            nonce = payload.nonce.copyOf(),
            ciphertext = payload.ciphertext.copyOf(),
            algorithm = payload.algorithm,
            ephemeralPublicKey = payload.ephemeralPublicKey.copyOf(),
        )
        assertEquals(payload, copy)
    }
}
