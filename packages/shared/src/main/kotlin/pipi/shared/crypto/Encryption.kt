package pipi.shared.crypto

/**
 * Device install identity. Private key material stays behind [privateKeyHandle]
 * (e.g. Android Keystore alias); it is never serialized as raw key bytes here.
 */
data class DeviceIdentity(
    val publicKey: ByteArray,
    val privateKeyHandle: String,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DeviceIdentity) return false
        return publicKey.contentEquals(other.publicKey) && privateKeyHandle == other.privateKeyHandle
    }

    override fun hashCode(): Int {
        var result = publicKey.contentHashCode()
        result = 31 * result + privateKeyHandle.hashCode()
        return result
    }
}

/**
 * Opaque ciphertext produced by [EncryptionService].
 * [ephemeralPublicKey] is the sender's ephemeral X.509-encoded EC public key for ECDH.
 */
data class CipherPayload(
    val nonce: ByteArray,
    val ciphertext: ByteArray,
    val algorithm: String,
    val ephemeralPublicKey: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CipherPayload) return false
        return nonce.contentEquals(other.nonce) &&
            ciphertext.contentEquals(other.ciphertext) &&
            algorithm == other.algorithm &&
            ephemeralPublicKey.contentEquals(other.ephemeralPublicKey)
    }

    override fun hashCode(): Int {
        var result = nonce.contentHashCode()
        result = 31 * result + ciphertext.contentHashCode()
        result = 31 * result + algorithm.hashCode()
        result = 31 * result + ephemeralPublicKey.contentHashCode()
        return result
    }
}

/** Algorithm id written into [CipherPayload.algorithm]. */
const val ALGORITHM_ECDH_P256_AES_256_GCM = "ECDH-P256+AES-256-GCM"

/**
 * Sole encrypt/decrypt contract for transit payloads and at-rest message storage.
 * Android provides the Keystore-backed implementation.
 */
interface EncryptionService {
    fun ensureDeviceIdentity(): DeviceIdentity

    fun encrypt(plaintext: ByteArray, recipientPublicKey: ByteArray): CipherPayload

    fun decrypt(payload: CipherPayload): ByteArray
}
