package eu.kanade.tachiyomi.data.track.simkl

import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklOAuth
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SimklApiTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `computeProgressUpdate adds only newly watched episodes`() {
        assertEquals(ProgressUpdate.Add(12..12), computeProgressUpdate(currentSeen = 11, targetSeen = 12))
        assertEquals(ProgressUpdate.Add(1..1), computeProgressUpdate(currentSeen = 0, targetSeen = 1))
        assertEquals(ProgressUpdate.Add(4..6), computeProgressUpdate(currentSeen = 3, targetSeen = 6))
    }

    @Test
    fun `computeProgressUpdate returns null when episode count is unchanged`() {
        assertNull(computeProgressUpdate(currentSeen = 11, targetSeen = 11))
        assertNull(computeProgressUpdate(currentSeen = 0, targetSeen = 0))
    }

    @Test
    fun `computeProgressUpdate removes only episodes above target when decremented`() {
        assertEquals(ProgressUpdate.Remove(11..12), computeProgressUpdate(currentSeen = 12, targetSeen = 10))
        assertEquals(ProgressUpdate.Remove(1..5), computeProgressUpdate(currentSeen = 5, targetSeen = 0))
    }

    @Test
    fun `computeProgressUpdate clamps negative values to zero`() {
        assertEquals(ProgressUpdate.Add(1..3), computeProgressUpdate(currentSeen = -2, targetSeen = 3))
        assertNull(computeProgressUpdate(currentSeen = -1, targetSeen = 0))
    }

    @Test
    fun `buildProgressJson includes only the requested episode range`() {
        val parsed = json.parseToJsonElement(buildProgressJson(remoteId = 42L, episodes = 11..12)).jsonObject
        val show = parsed["shows"]!!.jsonArray.single().jsonObject
        assertEquals(42L, show["ids"]!!.jsonObject["simkl"]!!.jsonPrimitive.content.toLong())
        val season = show["seasons"]!!.jsonArray.single().jsonObject
        assertEquals(1, season["number"]!!.jsonPrimitive.int)
        val numbers = season["episodes"]!!.jsonArray.map { it.jsonObject["number"]!!.jsonPrimitive.int }
        assertEquals(listOf(11, 12), numbers)
    }

    @Test
    fun `updateLibAnime completing finale only adds finale and preserves earlier episodes`() = runTest {
        val recorded = mutableListOf<RecordedRequest>()
        val api = createApi(remoteWatchedCount = 11.0, inRemoteList = true, recorded = recorded)
        val track = createTrack(lastEpisodeSeen = 12.0, status = Simkl.COMPLETED)

        api.updateLibAnime(track)

        assertTrue(recorded.none { it.path == "/sync/history/remove" })
        val historyAdd = recorded.single { it.path == "/sync/history" }
        assertEquals(listOf(12), episodeNumbersFrom(historyAdd.body))

        val addToList = recorded.single { it.path == "/sync/add-to-list" }
        val statusTo = json.parseToJsonElement(addToList.body)
            .jsonObject["shows"]!!.jsonArray.single()
            .jsonObject["to"]!!.jsonPrimitive.content
        assertEquals("completed", statusTo)
    }

    @Test
    fun `updateLibAnime without episode change skips history endpoints`() = runTest {
        val recorded = mutableListOf<RecordedRequest>()
        val api = createApi(remoteWatchedCount = 11.0, inRemoteList = true, recorded = recorded)
        val track = createTrack(lastEpisodeSeen = 11.0, status = Simkl.WATCHING, score = 9.0)

        api.updateLibAnime(track)

        assertTrue(recorded.none { it.path == "/sync/history" || it.path == "/sync/history/remove" })
        assertTrue(recorded.any { it.path == "/sync/add-to-list" })
        assertTrue(recorded.any { it.path == "/sync/ratings" })
    }

    @Test
    fun `updateLibAnime decrementing episodes only removes dropped episodes`() = runTest {
        val recorded = mutableListOf<RecordedRequest>()
        val api = createApi(remoteWatchedCount = 12.0, inRemoteList = true, recorded = recorded)
        val track = createTrack(lastEpisodeSeen = 10.0, status = Simkl.WATCHING)

        api.updateLibAnime(track)

        assertTrue(recorded.none { it.path == "/sync/history" })
        val historyRemove = recorded.single { it.path == "/sync/history/remove" }
        assertEquals(listOf(11, 12), episodeNumbersFrom(historyRemove.body))
    }

    @Test
    fun `updateLibAnime for anime not yet on remote adds episode 1 without removing history`() = runTest {
        val recorded = mutableListOf<RecordedRequest>()
        val api = createApi(remoteWatchedCount = 0.0, inRemoteList = false, recorded = recorded)
        val track = createTrack(lastEpisodeSeen = 1.0, status = Simkl.WATCHING)

        api.updateLibAnime(track)

        assertTrue(recorded.none { it.path == "/sync/history/remove" })
        val historyAdd = recorded.single { it.path == "/sync/history" }
        assertEquals(listOf(1), episodeNumbersFrom(historyAdd.body))
    }

    private data class RecordedRequest(val path: String, val body: String)

    private fun episodeNumbersFrom(body: String): List<Int> {
        return json.parseToJsonElement(body)
            .jsonObject["shows"]!!.jsonArray.single()
            .jsonObject["seasons"]!!.jsonArray.single()
            .jsonObject["episodes"]!!.jsonArray
            .map { it.jsonObject["number"]!!.jsonPrimitive.int }
    }

    private fun createTrack(
        lastEpisodeSeen: Double,
        status: Long,
        score: Double = 8.0,
    ): AnimeTrack = AnimeTrack.create(TrackerManager.SIMKL).apply {
        remote_id = 12345L
        tracking_url = "/anime/12345"
        last_episode_seen = lastEpisodeSeen
        total_episodes = 12L
        this.status = status
        this.score = score
    }

    private fun createApi(
        remoteWatchedCount: Double,
        inRemoteList: Boolean,
        recorded: MutableList<RecordedRequest>,
    ): SimklApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val request = chain.request()
                    val bodyText = Buffer().apply { request.body?.writeTo(this) }.readUtf8()
                    val path = request.url.encodedPath
                    recorded += RecordedRequest(path, bodyText)

                    val responseJson = when {
                        path == "/sync/watched" && inRemoteList ->
                            """[{"result":true,"last_watched":"2026-11-20T12:00:00Z","list":"watching"}]"""

                        path == "/sync/watched" ->
                            """[{"result":false,"last_watched":null,"list":null}]"""

                        path.startsWith("/sync/all-items/") ->
                            """
                            {
                              "anime": [
                                {
                                  "show": {"title": "Test Show", "ids": {"simkl": 12345}},
                                  "movie": null,
                                  "total_episodes_count": 12,
                                  "watched_episodes_count": $remoteWatchedCount,
                                  "user_rating": 8
                                }
                              ],
                              "tv": null,
                              "movies": null
                            }
                            """.trimIndent()

                        else -> "{}"
                    }
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(responseJson.toResponseBody("application/json".toMediaType()))
                        .build()
                },
            )
            .build()
        val simkl = mockk<Simkl> {
            every { restoreToken() } returns SimklOAuth(
                accessToken = "test-token",
                expiresIn = 604_800L,
                refreshToken = "test-refresh",
            )
        }
        return SimklApi(client, SimklInterceptor(simkl, json), json)
    }
}
