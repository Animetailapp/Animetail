package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.test.runTest
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class VideoLinkCheckTest {

    private val requests = mutableListOf<Request>()
    private val sourceHeaders = headersOf("Referer", "https://source.example/")

    private fun hostAnswering(code: Int) = OkHttpClient.Builder().addInterceptor { chain ->
        requests += chain.request()
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("")
            .body("".toResponseBody()).build()
    }.build()

    private fun video(url: String) = Video(videoUrl = url, videoTitle = "1080p")

    @Test
    fun `a link the host serves works and only asks for its first byte`() = runTest {
        assertTrue(hostAnswering(206).canOpen(video("https://host.example/video.mp4"), sourceHeaders))
        assertEquals("bytes=0-0", requests.single().header("Range"))
        assertEquals("https://source.example/", requests.single().header("Referer"))
    }

    @Test
    fun `an expired link or an unreachable host doesn't work`() = runTest {
        val unreachable = OkHttpClient.Builder().addInterceptor { throw IOException("timeout") }.build()

        assertFalse(hostAnswering(403).canOpen(video("https://host.example/video.mp4"), sourceHeaders))
        assertFalse(unreachable.canOpen(video("https://host.example/video.mp4"), sourceHeaders))
    }

    @Test
    fun `a video served by the extension isn't requested`() = runTest {
        assertTrue(hostAnswering(404).canOpen(video("http://127.0.0.1:4000/token.mp4"), sourceHeaders))
        assertTrue(requests.isEmpty())
    }
}
