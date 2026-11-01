package pipi.shared.crypto

import java.security.KeyPair

/** In-memory [EncryptionService] for JVM tests (no Android Keystore). */
class SoftEncryptionService(
    private val keyPair: KeyPair = Ecies.generateEphemeralKeyPair(),
) : EncryptionService {
    override fun ensureDeviceIdentity(): DeviceIdentity =
        DeviceIdentity(publicKey = keyPair.public.encoded, privateKeyHandle = "soft")

    override fun encrypt(plaintext: ByteArray, recipientPublicKey: ByteArray): CipherPayload =
        Ecies.encrypt(plaintext, recipientPublicKey)

    override fun decrypt(payload: CipherPayload): ByteArray =
        Ecies.decrypt(payload, keyPair.private)

    val publicKey: ByteArray get() = keyPair.public.encoded
}
