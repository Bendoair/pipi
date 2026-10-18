package pipi.android.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShortenPublicKeyHashTest {
    @Test
    fun shortHashIsUnchanged() {
        assertEquals("abcd", shortenPublicKeyHash("abcd"))
    }

    @Test
    fun longHashKeepsEnds() {
        val hash = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        assertEquals("01234567…89abcdef", shortenPublicKeyHash(hash))
    }

    @Test
    fun directAddPreviewFormatsToken() {
        val hash = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        assertEquals(
            "alice # 01234567…89abcdef",
            formatDirectAddPreview("alice#$hash"),
        )
    }

    @Test
    fun directAddPreviewRequiresSeparator() {
        assertNull(formatDirectAddPreview("alice"))
        assertNull(formatDirectAddPreview(""))
    }
}
