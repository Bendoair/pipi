package pipi.shared.crypto

import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * JVM-portable ECDH (P-256) + HKDF-SHA256 + AES-256-GCM.
 * Android Keystore supplies [PrivateKey] for decrypt; encrypt uses an ephemeral soft keypair.
 */
object Ecies {
    private const val EC_CURVE = "secp256r1"
    private const val GCM_TAG_BITS = 128
    private const val NONCE_BYTES = 12
    private const val KEY_BYTES = 32
    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: ByteArray, recipientPublicKey: ByteArray): CipherPayload {
        val recipient = decodePublicKey(recipientPublicKey)
        val ephemeral = generateEphemeralKeyPair()
        val shared = agree(ephemeral.private, recipient)
        val key = hkdfSha256(shared, info = ALGORITHM_ECDH_P256_AES_256_GCM.toByteArray(), length = KEY_BYTES)
        val nonce = ByteArray(NONCE_BYTES).also { secureRandom.nextBytes(it) }
        val ciphertext = aesGcm(encrypt = true, key = key, nonce = nonce, input = plaintext)
        return CipherPayload(
            nonce = nonce,
            ciphertext = ciphertext,
            algorithm = ALGORITHM_ECDH_P256_AES_256_GCM,
            ephemeralPublicKey = ephemeral.public.encoded,
        )
    }

    fun decrypt(payload: CipherPayload, recipientPrivateKey: PrivateKey): ByteArray {
        require(payload.algorithm == ALGORITHM_ECDH_P256_AES_256_GCM) {
            "Unsupported algorithm: ${payload.algorithm}"
        }
        val ephemeral = decodePublicKey(payload.ephemeralPublicKey)
        val shared = agree(recipientPrivateKey, ephemeral)
        val key = hkdfSha256(shared, info = ALGORITHM_ECDH_P256_AES_256_GCM.toByteArray(), length = KEY_BYTES)
        return aesGcm(encrypt = false, key = key, nonce = payload.nonce, input = payload.ciphertext)
    }

    fun generateEphemeralKeyPair(): java.security.KeyPair {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec(EC_CURVE), secureRandom)
        return generator.generateKeyPair()
    }

    fun decodePublicKey(encoded: ByteArray): PublicKey {
        val factory = KeyFactory.getInstance("EC")
        return factory.generatePublic(X509EncodedKeySpec(encoded))
    }

    private fun agree(privateKey: PrivateKey, publicKey: PublicKey): ByteArray {
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(privateKey)
        agreement.doPhase(publicKey, true)
        return agreement.generateSecret()
    }

    private fun aesGcm(encrypt: Boolean, key: ByteArray, nonce: ByteArray, input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val mode = if (encrypt) Cipher.ENCRYPT_MODE else Cipher.DECRYPT_MODE
        cipher.init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        return cipher.doFinal(input)
    }

    /** HKDF-Extract + Expand (RFC 5869) with empty salt. */
    fun hkdfSha256(ikm: ByteArray, info: ByteArray, length: Int): ByteArray {
        val salt = ByteArray(32) // HashLen zeros for SHA-256
        val prk = hmacSha256(salt, ikm)
        val result = ByteArray(length)
        var t = ByteArray(0)
        var offset = 0
        var counter = 1
        while (offset < length) {
            val input = ByteArray(t.size + info.size + 1)
            System.arraycopy(t, 0, input, 0, t.size)
            System.arraycopy(info, 0, input, t.size, info.size)
            input[input.lastIndex] = counter.toByte()
            t = hmacSha256(prk, input)
            val copy = minOf(t.size, length - offset)
            System.arraycopy(t, 0, result, offset, copy)
            offset += copy
            counter++
        }
        return result
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }
}
