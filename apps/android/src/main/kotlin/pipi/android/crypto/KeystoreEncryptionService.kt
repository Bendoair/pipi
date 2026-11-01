package pipi.android.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import pipi.shared.crypto.CipherPayload
import pipi.shared.crypto.DeviceIdentity
import pipi.shared.crypto.Ecies
import pipi.shared.crypto.EncryptionService
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.spec.ECGenParameterSpec

/**
 * Keystore-backed [EncryptionService]. Identity is a single EC P-256 keypair created
 * once per install; payload encrypt/decrypt is [Ecies] (ephemeral ECDH + AES-GCM).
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

    override fun encrypt(plaintext: ByteArray, recipientPublicKey: ByteArray): CipherPayload =
        Ecies.encrypt(plaintext, recipientPublicKey)

    override fun decrypt(payload: CipherPayload): ByteArray {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val entry = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.PrivateKeyEntry
            ?: error("Device identity missing; call ensureDeviceIdentity first")
        return Ecies.decrypt(payload, entry.privateKey)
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
        // SIGN|VERIFY alongside AGREE_KEY: required digests for signing, and better OEM
        // compatibility than AGREE_KEY alone (which crashed on some devices at generate).
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_AGREE_KEY or
                KeyProperties.PURPOSE_SIGN or
                KeyProperties.PURPOSE_VERIFY,
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setKeySize(256)
            .setDigests(KeyProperties.DIGEST_SHA256)
            .build()
        generator.initialize(spec)
        generator.generateKeyPair()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "pipi.device.identity"
    }
}
