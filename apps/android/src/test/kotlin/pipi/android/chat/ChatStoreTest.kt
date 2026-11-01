package pipi.android.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatStoreTest {
    @Test
    fun sendAppendsMineMessageToCurrent() {
        val store = ChatStore()
        store.ensureSession(peerId = "peer-x", username = "x")
        val before = store.sessions.value.getValue("peer-x").currentMessages.size

        store.send(peerId = "peer-x", text = "  hello  ")

        val session = store.sessions.value.getValue("peer-x")
        assertEquals(before + 1, session.currentMessages.size)
        val last = session.currentMessages.last()
        assertEquals("hello", last.text)
        assertTrue(last.isMine)
    }

    @Test
    fun sendIgnoresBlank() {
        val store = ChatStore()
        store.ensureSession(peerId = "peer-y", username = "y")
        val before = store.sessions.value.getValue("peer-y").currentMessages.size

        store.send(peerId = "peer-y", text = "   ")
        store.send(peerId = "peer-y", text = "")

        assertEquals(before, store.sessions.value.getValue("peer-y").currentMessages.size)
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
}
