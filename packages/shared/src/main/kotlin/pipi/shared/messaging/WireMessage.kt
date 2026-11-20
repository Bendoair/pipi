package pipi.shared.messaging

import java.util.Base64
import kotlinx.serialization.Serializable
import pipi.shared.crypto.CipherPayload

/** DataChannel label for the pipi messaging protocol over WebRTC. */
const val PIPI_MSG_ALPN = "pipi-msg"

/**
 * Encrypted chat frame on the wire. Plaintext never appears here.
 * [senderPublicKey] is standard base64 of the sender device public key.
 */
@Serializable
data class WireMessage(
    val id: String,
    val senderPublicKey: String,
    val nonce: String,
    val ciphertext: String,
    val algorithm: String,
    val ephemeralPublicKey: String,
    val sentAtEpochMs: Long,
)

fun WireMessage.toCipherPayload(): CipherPayload =
    CipherPayload(
        nonce = Base64.getDecoder().decode(nonce),
        ciphertext = Base64.getDecoder().decode(ciphertext),
        algorithm = algorithm,
        ephemeralPublicKey = Base64.getDecoder().decode(ephemeralPublicKey),
    )

fun CipherPayload.toWireFields(): WireCipherFields =
    WireCipherFields(
        nonce = Base64.getEncoder().encodeToString(nonce),
        ciphertext = Base64.getEncoder().encodeToString(ciphertext),
        algorithm = algorithm,
        ephemeralPublicKey = Base64.getEncoder().encodeToString(ephemeralPublicKey),
    )

data class WireCipherFields(
    val nonce: String,
    val ciphertext: String,
    val algorithm: String,
    val ephemeralPublicKey: String,
)

fun wireMessage(
    id: String,
    senderPublicKeyBase64: String,
    payload: CipherPayload,
    sentAtEpochMs: Long,
): WireMessage {
    val fields = payload.toWireFields()
    return WireMessage(
        id = id,
        senderPublicKey = senderPublicKeyBase64,
        nonce = fields.nonce,
        ciphertext = fields.ciphertext,
        algorithm = fields.algorithm,
        ephemeralPublicKey = fields.ephemeralPublicKey,
        sentAtEpochMs = sentAtEpochMs,
    )
}
