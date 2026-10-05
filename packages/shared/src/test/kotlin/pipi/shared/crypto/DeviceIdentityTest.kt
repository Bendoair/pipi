package pipi.shared.crypto

import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceIdentityTest {
    @Test
    fun equalityUsesKeyBytesAndHandle() {
        val key = byteArrayOf(1, 2, 3)
        val a = DeviceIdentity(publicKey = key, privateKeyHandle = "alias")
        val b = DeviceIdentity(publicKey = byteArrayOf(1, 2, 3), privateKeyHandle = "alias")
        assertEquals(a, b)
    }
}
