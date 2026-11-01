package pipi.android.p2p

import java.security.interfaces.ECPublicKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.bouncycastle.asn1.ASN1ObjectIdentifier
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.asn1.x9.X9ObjectIdentifiers

class SelfSignedQuicCertTest {
    @Test
    fun certEmbedsNamedSecp256r1Curve() {
        val (store, keyPair) = SelfSignedQuicCert.createKeyStore()
        val cert = store.getCertificate(SelfSignedQuicCert.ALIAS)
        assertNotNull(cert)
        assertTrue(cert.publicKey is ECPublicKey)
        assertEquals("EC", cert.publicKey.algorithm)

        val spki = SubjectPublicKeyInfo.getInstance(cert.publicKey.encoded)
        val algId = spki.algorithm
        assertEquals(X9ObjectIdentifiers.id_ecPublicKey, algId.algorithm)
        // Named curve OID for secp256r1 / prime256v1.
        val curveOid = ASN1ObjectIdentifier.getInstance(algId.parameters)
        assertEquals("1.2.840.10045.3.1.7", curveOid.id)

        assertEquals(keyPair.public.encoded.toList(), cert.publicKey.encoded.toList())
    }
}
