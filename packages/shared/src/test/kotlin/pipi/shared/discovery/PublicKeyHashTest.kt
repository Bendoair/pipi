package pipi.shared.discovery

import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PublicKeyHashTest {
    @Test
    fun hashIsLowercaseSha256OfDecodedKeyBytes() {
        val publicKey = Base64.getEncoder().encodeToString(byteArrayOf(0, 1))
        assertEquals(
            "b413f47d13ee2fe6c845b2ee141af81de858df4ec549a58b7970bb96645bc8d2",
            publicKeyHash(publicKey),
        )
    }

    @Test
    fun canonicalPublicKeyCollapsesEquivalentEncodings() {
        val standard = Base64.getEncoder().encodeToString(byteArrayOf(1, 2))
        val withoutPadding = standard.trimEnd('=')
        assertNotEquals(standard, withoutPadding)
        assertEquals(standard, canonicalPublicKey(withoutPadding))
        assertEquals(publicKeyHash(standard), publicKeyHash(withoutPadding))
    }
}
