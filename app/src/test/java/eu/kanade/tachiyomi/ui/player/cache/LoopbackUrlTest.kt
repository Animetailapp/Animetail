package eu.kanade.tachiyomi.ui.player.cache

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class LoopbackUrlTest {

    @Test
    fun `a segment from an extension's local server keeps its key when the port changes`() {
        val before = "http://localhost:34159/_kp/1/https/cdn.example/seg-7.png".toHttpUrl()
        val after = "http://localhost:41955/_kp/1/https/cdn.example/seg-7.png".toHttpUrl()

        assertEquals(before.storageKey(), after.storageKey())
    }

    @Test
    fun `localhost resolves to the device without asking the source dns`() {
        val dns = LoopbackDns { error("asked for $it") }

        assertEquals(true, dns.lookup("localhost").single().isLoopbackAddress)
    }

    @Test
    fun `remote urls keep their port`() {
        val url = "https://cdn.example:8443/seg-7.ts".toHttpUrl()

        assertEquals(url.toString(), url.storageKey())
        assertNotEquals(url.storageKey(), "https://cdn.example/seg-7.ts".toHttpUrl().storageKey())
    }
}
