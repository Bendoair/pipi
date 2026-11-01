package pipi.android.p2p

import java.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import pipi.shared.crypto.SoftEncryptionService
import pipi.shared.messaging.toCipherPayload
import pipi.shared.messaging.wireMessage

class PeerSessionLoopbackTest {
    @Test
    fun clientSendsEncryptedChatToLocalServer() = runBlocking {
        val serverKeys = SoftEncryptionService()
        val clientKeys = SoftEncryptionService()
        val serverPub = Base64.getEncoder().encodeToString(serverKeys.publicKey)
        val clientPub = Base64.getEncoder().encodeToString(clientKeys.publicKey)

        val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val clientScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val server = PeerSessionManager(serverScope, serverPub)
        val client = PeerSessionManager(clientScope, clientPub)

        val port = freeUdpPort()
        server.start(port)

        val received = CountDownLatch(1)
        val eventsJob = serverScope.launch {
            server.events.collect { event ->
                if (event is PeerEvent.Message) {
                    val plain = serverKeys.decrypt(event.message.toCipherPayload()).decodeToString()
                    if (plain == "loopback-hi") {
                        received.countDown()
                    }
                }
            }
        }

        try {
            client.connect(serverPub, "127.0.0.1", port)
            Thread.sleep(500)
            val payload = clientKeys.encrypt(
                "loopback-hi".encodeToByteArray(),
                serverKeys.publicKey,
            )
            val wire = wireMessage(
                id = "loop-1",
                senderPublicKeyBase64 = clientPub,
                payload = payload,
                sentAtEpochMs = System.currentTimeMillis(),
            )
            client.send(serverPub, wire)
            assertTrue("server did not receive chat frame", received.await(8, TimeUnit.SECONDS))
        } finally {
            eventsJob.cancel()
            client.stop()
            server.stop()
            clientScope.cancel()
            serverScope.cancel()
        }
    }

    private fun freeUdpPort(): Int {
        java.net.DatagramSocket().use { socket ->
            return socket.localPort
        }
    }
}
