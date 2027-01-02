package eu.kanade.tachiyomi.data.debrid

import okio.ByteString.Companion.encodeUtf8
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class DebridKeysTest {

    private val link = "https://torrentio.strem.fun/resolve/realdebrid/SECRET123/a1b2c3/null/0/Episode%201.mkv"

    @Test
    fun `hides the key and keeps the rest of the link`() {
        assertEquals(
            "Failed: https://torrentio.strem.fun/resolve/realdebrid/<redacted>/a1b2c3/null/0/Episode%201.mkv: HTTP 429",
            DebridKeys.redact("Failed: $link: HTTP 429"),
        )
    }

    @Test
    fun `hides the key of the extension's configuration`() {
        val base = "https://torrentio.strem.fun/providers=nyaasi"

        assertEquals("$base|torbox=<redacted>/stream", DebridKeys.redact("$base|torbox=SECRET-123/stream"))
        assertEquals("$base%7Cputio%3D<redacted>%7Climit", DebridKeys.redact("$base%7Cputio%3D12%40SECRET%7Climit"))
        assertEquals("realdebrid=<redacted>", DebridKeys.redact("realdebrid=SECRET123"))
    }

    @Test
    fun `hides a link encoded in the url of the local proxy, even cut`() {
        val encoded = link.encodeUtf8().base64Url()

        for (length in listOf(encoded.length, encoded.length - 1, encoded.length - 2, encoded.length - 3)) {
            val line = "Failed to open http://127.0.0.1:4000/token/${encoded.take(length)}"
            assertFalse(encoded.take(40) in DebridKeys.redact(line))
        }
    }

    @Test
    fun `leaves everything else as it is`() {
        val encoded = "https://cdn.example/video.mp4".encodeUtf8().base64Url()
        val line = "Real-Debrid video at http://127.0.0.1:4000/token/$encoded/-/video.mp4"

        assertEquals(line, DebridKeys.redact(line))
    }
}
