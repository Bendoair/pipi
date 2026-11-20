package pipi.shared.messaging

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import pipi.shared.crypto.Ecies

class FrameCodecTest {
    @Test
    fun writeThenReadChat() {
        val recipient = Ecies.generateEphemeralKeyPair()
        val payload = Ecies.encrypt("hi".encodeToByteArray(), recipient.public.encoded)
        val message = wireMessage(
            id = "1",
            senderPublicKeyBase64 = "abc",
            payload = payload,
            sentAtEpochMs = 9L,
        )
        val envelope = WireEnvelope.chat(message)
        val buffer = ByteArrayOutputStream()
        FrameCodec.write(buffer, envelope)
        val decoded = FrameCodec.read(ByteArrayInputStream(buffer.toByteArray()))
        assertEquals(envelope, decoded)
    }

    @Test
    fun writeThenReadHello() {
        val envelope = WireEnvelope.hello("c2VuZGVy")
        val buffer = ByteArrayOutputStream()
        FrameCodec.write(buffer, envelope)
        assertEquals(envelope, FrameCodec.read(ByteArrayInputStream(buffer.toByteArray())))
    }

    @Test
    fun emptyStreamReturnsNull() {
        assertNull(FrameCodec.read(ByteArrayInputStream(ByteArray(0))))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val envelope = WireEnvelope.hello("c2VuZGVy")
        assertEquals(envelope, FrameCodec.decode(FrameCodec.encode(envelope)))
    }
}
