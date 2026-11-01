package pipi.shared.messaging

import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import pipi.shared.crypto.Ecies

class PeerRaceTest {
    @Test
    fun dialPreferenceIsAntisymmetric() {
        val a = Base64.getEncoder().encodeToString(Ecies.generateEphemeralKeyPair().public.encoded)
        val b = Base64.getEncoder().encodeToString(Ecies.generateEphemeralKeyPair().public.encoded)
        val aDials = shouldDialAsClient(a, b)
        val bDials = shouldDialAsClient(b, a)
        assertTrue(aDials != bDials)
        if (aDials) {
            assertTrue(shouldDialAsClient(a, b))
            assertFalse(shouldDialAsClient(b, a))
        } else {
            assertFalse(shouldDialAsClient(a, b))
            assertTrue(shouldDialAsClient(b, a))
        }
    }
}
