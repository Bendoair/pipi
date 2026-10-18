package pipi.android.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import pipi.shared.crypto.CipherPayload
import pipi.shared.crypto.DeviceIdentity
import pipi.shared.crypto.EncryptionService
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.spec.ECGenParameterSpec

/**
 * Keystore-backed [EncryptionService]. Payload encrypt/decrypt algorithms are fixed in a later slice;
 * this stub owns identity ensure-or-generate on launch.
 */
class KeystoreEncryptionService(
    @Suppress("unused") private val context: Context,
) : EncryptionService {
    override fun ensureDeviceIdentity(): DeviceIdentity {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            generateKeyPair()
        }
        val entry = keyStore.getEntry(KEY_ALIAS, null) as KeyStore.PrivateKeyEntry
        val publicKey = entry.certificate.publicKey.encoded
        return DeviceIdentity(publicKey = publicKey, privateKeyHandle = KEY_ALIAS)
    }

    override fun encrypt(plaintext: ByteArray, recipientPublicKey: ByteArray): CipherPayload {
        throw UnsupportedOperationException("Payload encryption lands with the messaging slice")
    }

    override fun decrypt(payload: CipherPayload): ByteArray {
        throw UnsupportedOperationException("Payload decryption lands with the messaging slice")
    }

    /** Removes the install identity from Keystore. Next [ensureDeviceIdentity] creates a new keypair. */
    fun wipeDeviceIdentity() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private fun generateKeyPair() {
        val generator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
        )
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .build()
        generator.initialize(spec)
        generator.generateKeyPair()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "pipi.device.identity"
    }
}
