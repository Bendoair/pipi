package pipi.shared.messaging

import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionIdsTest {
    @Test
    fun sessionIdIsOrderIndependent() {
        val a = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3))
        val b = Base64.getEncoder().encodeToString(byteArrayOf(9, 8, 7))
        assertEquals(sessionIdFor(a, b), sessionIdFor(b, a))
    }
}
