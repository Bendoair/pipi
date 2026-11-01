package pipi.android.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatBubblesTest {
    @Test
    fun emptyListYieldsNoBubbles() {
        assertTrue(emptyList<ChatMessage>().toBubbles().isEmpty())
    }

    @Test
    fun mergesConsecutiveSameSideWithNewlines() {
        val bubbles = listOf(
            ChatMessage(id = "1", text = "one", isMine = true),
            ChatMessage(id = "2", text = "two", isMine = true),
            ChatMessage(id = "3", text = "three", isMine = false),
        ).toBubbles()

        assertEquals(2, bubbles.size)
        assertEquals("one\ntwo", bubbles[0].text)
        assertTrue(bubbles[0].isMine)
        assertEquals("1", bubbles[0].id)
        assertEquals("three", bubbles[1].text)
        assertEquals(false, bubbles[1].isMine)
    }

    @Test
    fun sideChangeStartsNewBubble() {
        val bubbles = listOf(
            ChatMessage(id = "a", text = "hi", isMine = false),
            ChatMessage(id = "b", text = "hello", isMine = true),
            ChatMessage(id = "c", text = "again", isMine = false),
        ).toBubbles()

        assertEquals(3, bubbles.size)
        assertEquals(listOf("hi", "hello", "again"), bubbles.map { it.text })
        assertEquals(listOf(false, true, false), bubbles.map { it.isMine })
    }
}
