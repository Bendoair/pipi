package pipi.android.chat

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.Rule
import pipi.shared.crypto.SoftEncryptionService

class ChatStoreTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun sendAppendsMineMessageToCurrent() {
        val store = ChatStore()
        store.ensureSession(peerId = "peer-x", username = "x")

        store.send(peerId = "peer-x", text = "  hello  ")

        val session = store.sessions.value.getValue("peer-x")
        assertEquals(1, session.currentMessages.size)
        val last = session.currentMessages.last()
        assertEquals("hello", last.text)
        assertTrue(last.isMine)
    }

    @Test
    fun sendIgnoresBlank() {
        val store = ChatStore()
        store.ensureSession(peerId = "peer-y", username = "y")

        store.send(peerId = "peer-y", text = "   ")
        store.send(peerId = "peer-y", text = "")

        assertEquals(0, store.sessions.value.getValue("peer-y").currentMessages.size)
    }

    @Test
    fun receiveAppendsTheirsToCurrent() {
        val store = ChatStore()
        store.ensureSession(peerId = "peer-z", username = "z")

        store.receive(peerId = "peer-z", text = "pong")

        val last = store.sessions.value.getValue("peer-z").currentMessages.last()
        assertEquals("pong", last.text)
        assertEquals(false, last.isMine)
    }

    @Test
    fun disconnectFoldsCurrentIntoLogAndClearsPing() {
        val store = ChatStore()
        store.ensureSession(peerId = "peer-d", username = "d")
        store.send(peerId = "peer-d", text = "one")
        store.receive(peerId = "peer-d", text = "two")
        store.updatePing(peerId = "peer-d", pingMs = 42)

        store.onDisconnect(peerId = "peer-d")

        val session = store.sessions.value.getValue("peer-d")
        assertEquals(2, session.logMessages.size)
        assertTrue(session.currentMessages.isEmpty())
        assertNull(session.peerPingMs)
    }

    @Test
    fun encryptedPersistenceRoundTrip() {
        val crypto = SoftEncryptionService()
        val file = File(tempFolder.root, "sessions.json.enc")
        val persistence = ChatPersistence(
            file = file,
            encryptionService = crypto,
            selfPublicKey = crypto.publicKey,
        )
        val store = ChatStore(persistence = persistence)
        store.ensureSession(peerId = "peer-p", username = "pat")
        store.send(peerId = "peer-p", text = "persisted")

        val reloaded = ChatStore(persistence = ChatPersistence(
            file = file,
            encryptionService = crypto,
            selfPublicKey = crypto.publicKey,
        ))
        val session = reloaded.sessions.value.getValue("peer-p")
        assertEquals("pat", session.username)
        assertEquals("persisted", session.currentMessages.single().text)
    }
}
