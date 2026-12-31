package eu.kanade.tachiyomi.ui.player.cache

import fi.iki.elonen.NanoHTTPD
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList

class RememberedRedirectsTest {

    private val host = RedirectingHost().apply { start(NanoHTTPD.SOCKET_READ_TIMEOUT, true) }
    private val client = OkHttpClient.Builder().addInterceptor(RememberedRedirects()).build()

    @AfterEach
    fun afterEach() = host.stop()

    @Test
    fun `later parts go straight to the target`() {
        repeat(3) { assertEquals(206, get("/link")) }

        assertEquals(listOf("/link", "/file1", "/file1", "/file1"), host.requests)
    }

    @Test
    fun `an expired target is resolved again`() {
        get("/link")
        host.current = "/file2"

        assertEquals(206, get("/link"))
        assertEquals(listOf("/link", "/file1", "/file1", "/link", "/file2"), host.requests)
    }

    @Test
    fun `a playlist is always asked for at its own link`() {
        repeat(2) { assertEquals(200, get("/playlist")) }

        assertEquals(listOf("/playlist", "/whole", "/playlist", "/whole"), host.requests)
    }

    private fun get(path: String): Int {
        val url = "http://127.0.0.1:${host.listeningPort}$path"
        return client.newCall(Request.Builder().url(url).header("Range", "bytes=0-0").build()).execute().use { it.code }
    }

    /** Redirects `/link` to [current], the only file that hasn't expired. */
    private class RedirectingHost : NanoHTTPD("127.0.0.1", 0) {
        val requests = CopyOnWriteArrayList<String>()

        @Volatile var current = "/file1"

        override fun serve(session: IHTTPSession): Response {
            requests += session.uri
            return when (session.uri) {
                "/link" -> redirect(current)
                "/playlist" -> redirect("/whole")
                "/whole" -> newFixedLengthResponse("#EXTM3U")
                current -> newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, "video/mp4", "a")
                else -> newFixedLengthResponse(Response.Status.FORBIDDEN, MIME_PLAINTEXT, "")
            }
        }

        private fun redirect(target: String) =
            newFixedLengthResponse(Response.Status.REDIRECT, MIME_PLAINTEXT, "").apply { addHeader("Location", target) }
    }
}
