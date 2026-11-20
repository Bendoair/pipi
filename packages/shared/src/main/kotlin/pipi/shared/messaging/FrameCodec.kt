package pipi.shared.messaging

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

/** Length-prefixed UTF-8 JSON frames for [WireEnvelope]. */
object FrameCodec {
    fun write(output: OutputStream, envelope: WireEnvelope) {
        val bytes = json.encodeToString(envelope).encodeToByteArray()
        val data = DataOutputStream(output)
        data.writeInt(bytes.size)
        data.write(bytes)
        data.flush()
    }

    fun encode(envelope: WireEnvelope): ByteArray {
        val buffer = ByteArrayOutputStream()
        write(buffer, envelope)
        return buffer.toByteArray()
    }

    fun read(input: InputStream): WireEnvelope? {
        val data = DataInputStream(input)
        val length = try {
            data.readInt()
        } catch (_: Exception) {
            return null
        }
        require(length in 1..1_048_576) { "invalid frame length: $length" }
        val bytes = ByteArray(length)
        data.readFully(bytes)
        return json.decodeFromString(WireEnvelope.serializer(), bytes.decodeToString())
    }

    fun decode(bytes: ByteArray): WireEnvelope? =
        read(ByteArrayInputStream(bytes))
}
