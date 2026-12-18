package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CastCodecProbeTest {

    private val mediaPlaylist = """
        #EXTM3U
        #EXT-X-TARGETDURATION:10
        #EXTINF:10.0,
        seg-1.ts
        #EXT-X-ENDLIST
    """.trimIndent()

    @Test
    fun `HLS stream whose segments the host refuses is broken`() = runTest {
        val probe = probeAnswering(mapOf("index.m3u8" to (200 to mediaPlaylist), "seg-1.ts" to (403 to "")))

        assertEquals(CastVideoProbe.BROKEN, probe.probe(video("https://cdn.example/index.m3u8")))
    }

    @Test
    fun `HLS stream with a readable first segment is playable`() = runTest {
        val probe = probeAnswering(mapOf("index.m3u8" to (200 to mediaPlaylist), "seg-1.ts" to (200 to "G")))

        assertEquals(CastVideoProbe.PLAYABLE, probe.probe(video("https://cdn.example/index.m3u8")))
    }

    @Test
    fun `refused progressive video is broken`() = runTest {
        val probe = probeAnswering(mapOf("video.mp4" to (403 to "")))

        assertEquals(CastVideoProbe.BROKEN, probe.probe(video("https://cdn.example/video.mp4")))
    }

    private fun video(url: String) = Video(videoUrl = url, videoTitle = "1080p")

    private fun probeAnswering(answers: Map<String, Pair<Int, String>>): CastCodecProbe {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val (code, body) = answers.getValue(request.url.pathSegments.last())
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("")
                    .body(body.toResponseBody("application/octet-stream".toMediaType()))
                    .build()
            }
            .build()
        return CastCodecProbe(client)
    }
}
