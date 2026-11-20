package pipi.shared.messaging

import kotlinx.serialization.Serializable

@Serializable
enum class WireEnvelopeType {
    HELLO,
    CHAT,
}

/** Outer length-prefixed JSON frame. [HELLO] binds a DataChannel to a device public key. */
@Serializable
data class WireEnvelope(
    val type: WireEnvelopeType,
    val senderPublicKey: String? = null,
    val message: WireMessage? = null,
) {
    companion object {
        fun hello(senderPublicKeyBase64: String): WireEnvelope =
            WireEnvelope(type = WireEnvelopeType.HELLO, senderPublicKey = senderPublicKeyBase64)

        fun chat(message: WireMessage): WireEnvelope =
            WireEnvelope(
                type = WireEnvelopeType.CHAT,
                senderPublicKey = message.senderPublicKey,
                message = message,
            )
    }
}
