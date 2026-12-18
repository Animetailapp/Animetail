package eu.kanade.tachiyomi.util

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime

class AniChartApiTest {

    private val stored = Pair(7, 1_900_000_000L)
    private val requestedUrls = mutableListOf<String>()
    private val requestedBodies = mutableListOf<String>()

    private fun apiAnswering(answer: (url: String) -> Pair<Int, String>): AniChartApi {
        val interceptor = Interceptor { chain ->
            val request = chain.request()
            requestedUrls += request.url.toString()
            val buffer = okio.Buffer()
            request.body?.writeTo(buffer)
            requestedBodies += buffer.readUtf8()
            val (code, body) = answer(request.url.toString())
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("test")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return AniChartApi(OkHttpClient.Builder().addInterceptor(interceptor).build())
    }

    @Test
    fun `rate limited Simkl calendar keeps the stored airing time`() = runTest {
        val api = apiAnswering { 429 to "" }

        api.getSimklAiringEpisodeData(5L, stored) shouldBe stored
    }

    @Test
    fun `failed MAL to AniList id lookup keeps the stored time and never queries id 0`() = runTest {
        val calendar = """[{"date":"2099-01-01T00:00:00Z","ids":{"simkl_id":5,"mal":"77"}}]"""
        val api = apiAnswering { url ->
            if (url.contains("simkl")) 200 to calendar else 429 to ""
        }

        api.getSimklAiringEpisodeData(5L, stored) shouldBe stored

        requestedBodies.none { it.contains("Media(id:0") } shouldBe true
    }

    @Test
    fun `MAL id without an AniList entry skips the AniList airing query`() = runTest {
        val calendar = """[{"date":"2099-01-01T00:00:00Z","ids":{"simkl_id":5,"mal":"77"}}]"""
        val api = apiAnswering { url ->
            if (url.contains("simkl")) 200 to calendar else 200 to """{"data":{"Media":null}}"""
        }

        api.getSimklAiringEpisodeData(5L, stored) shouldBe stored

        requestedBodies.count { it.contains("nextAiringEpisode") } shouldBe 0
    }

    @Test
    fun `no linked tracker keeps the stored airing time`() = runTest {
        val anime = Anime.create().copy(viewerFlags = (stored.first.toLong() shl 8) or (stored.second shl 24))
        val api = apiAnswering { 200 to "" }

        api.loadAiringTime(anime, emptyList(), manualFetch = true) shouldBe stored

        requestedUrls shouldBe emptyList()
    }
}
