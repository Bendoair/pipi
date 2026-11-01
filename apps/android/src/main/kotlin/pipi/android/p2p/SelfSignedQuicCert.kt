package pipi.android.p2p

import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.Security
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.util.Date
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder

/**
 * Soft (non-Keystore) EC P-256 key + self-signed cert for QUIC/TLS only.
 * App-level confidentiality still uses [pipi.shared.crypto.EncryptionService].
 *
 * Keypair comes from the **platform** JCA (Android's BC stub has no EC KeyPairGenerator).
 * BouncyCastle is used only to assemble the X.509 cert. Pass [CURVE_NAME] into Kwik's
 * `withKeyStore(..., ecCurve)` because Android often cannot auto-match EC params.
 */
object SelfSignedQuicCert {
    const val ALIAS = "pipi.quic"
    const val CURVE_NAME = "secp256r1"
    private const val PASSWORD = "pipi-quic"
    private const val PROVIDER = BouncyCastleProvider.PROVIDER_NAME

    fun password(): CharArray = PASSWORD.toCharArray()

    fun createKeyStore(validityDays: Int = 825): Pair<KeyStore, KeyPair> {
        ensureBcProvider()
        // Platform provider — do not request "BC" here (Android ships an incomplete BC).
        val keyPair = KeyPairGenerator.getInstance("EC").run {
            initialize(ECGenParameterSpec(CURVE_NAME), SecureRandom())
            generateKeyPair()
        }
        val cert = selfSigned(keyPair, validityDays)
        val store = KeyStore.getInstance("PKCS12").apply { load(null, null) }
        store.setKeyEntry(ALIAS, keyPair.private, password(), arrayOf(cert))
        return store to keyPair
    }

    private fun selfSigned(keyPair: KeyPair, validityDays: Int): X509Certificate {
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 60_000L)
        val notAfter = Date(now + validityDays * 86_400_000L)
        val subject = X500Name("CN=pipi-peer")
        val spki = SubjectPublicKeyInfo.getInstance(keyPair.public.encoded)
        val builder = JcaX509v3CertificateBuilder(
            subject,
            BigInteger(160, SecureRandom()),
            notBefore,
            notAfter,
            subject,
            spki,
        )
        // Sign with platform ECDSA; convert cert bytes with full BC after stub removal.
        val signer = JcaContentSignerBuilder("SHA256withECDSA").build(keyPair.private)
        return JcaX509CertificateConverter()
            .setProvider(PROVIDER)
            .getCertificate(builder.build(signer))
    }

    private fun ensureBcProvider() {
        // Replace Android's incomplete "BC" stub with the app’s full BouncyCastle.
        Security.removeProvider(PROVIDER)
        Security.insertProviderAt(BouncyCastleProvider(), 1)
    }
}
