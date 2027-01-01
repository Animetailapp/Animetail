package com.animetail.desktop

import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class DesktopWebViewCdpTest {

    @Test
    fun interceptsJsTriggeredStreamRequestViaHeadlessBrowser() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        val streamPath = "/live/master.m3u8?token=abc"
        val html = """
            <!doctype html>
            <html><body>
            <script>
              setTimeout(() => { fetch('$streamPath').catch(() => {}); }, 50);
            </script>
            </body></html>
        """.trimIndent()
        server.createContext("/player") { ex ->
            val bytes = html.toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.createContext("/live/master.m3u8") { ex ->
            val bytes = "#EXTM3U\n".toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/vnd.apple.mpegurl")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()

        val tempDir = createTempDir("webview-test-")
        val context = Context(tempDir)
        val webView = WebView(context)
        val capturedUrl = AtomicReference<String?>(null)
        val latch = CountDownLatch(1)

        try {
            webView.getSettings().setJavaScriptEnabled(true)
            webView.getSettings().setDomStorageEnabled(true)
            webView.getSettings().setDatabaseEnabled(true)
            webView.getSettings().setUseWideViewPort(true)
            webView.getSettings().setLoadWithOverviewMode(true)
            webView.getSettings().setUserAgentString("AnimetailDesktopTest/1.0")
            webView.setWebViewClient(object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? {
                    val u = request.getUrl().toString()
                    if (u.contains(".m3u8")) {
                        capturedUrl.set(u)
                        latch.countDown()
                    }
                    return super.shouldInterceptRequest(view, request)
                }
            })
            webView.loadUrl("http://127.0.0.1:$port/player", mapOf("Referer" to "http://127.0.0.1:$port/"))

            val found = latch.await(20, TimeUnit.SECONDS)
            assertTrue(found, "Expected headless WebView to intercept JS-triggered .m3u8 request")
            val url = capturedUrl.get()
            assertNotNull(url)
            assertEquals("http://127.0.0.1:$port$streamPath", url)
        } finally {
            webView.stopLoading()
            webView.destroy()
            server.stop(0)
            tempDir.deleteRecursively()
        }
    }

    private fun createTempDir(prefix: String): File =
        java.nio.file.Files.createTempDirectory(prefix).toFile()
}
