package eu.kanade.tachiyomi.data.track.comick

import android.content.Context
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.presentation.track.buildScoreSelections
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack
import eu.kanade.tachiyomi.data.track.TrackerDependencies
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.comick.dto.ComickOAuth
import eu.kanade.tachiyomi.network.NetworkHelper
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.domain.track.anime.interactor.UpsertAnimeTrack
import tachiyomi.domain.track.manga.interactor.UpsertMangaTrack
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

class ComickApiTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `refreshTokenRequest uses Animetail client id and Comick token endpoint`() {
        val request = ComickApi.refreshTokenRequest("sample-refresh-token")

        assertEquals("POST", request.method)
        assertEquals("https://comick.dev/api/auth/oauth2/token", request.url.toString())
        assertEquals("application/json; charset=utf-8", request.header("Accept"))

        val form = readFormBody(request.body as FormBody)
        assertEquals(
            mapOf(
                "grant_type" to "refresh_token",
                "client_id" to "ShrpogAUbwPIYroNDRnCazEHNZpxoRPT",
                "refresh_token" to "sample-refresh-token",
                "resource" to "https://api.comick.dev/integrations/v1",
            ),
            form,
        )
    }

    @Test
    fun `getAccessToken sends Animetail client id, callback uri, and parses token response`() = runTest {
        var capturedUrl: String? = null
        var capturedMethod: String? = null
        var capturedForm: Map<String, String> = emptyMap()

        val client = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val request = chain.request()
                    capturedUrl = request.url.toString()
                    capturedMethod = request.method
                    capturedForm = readFormBody(request.body as FormBody)

                    val body = """
                        {
                          "access_token": "sample-access-token",
                          "expires_at": 1800000000,
                          "refresh_token": "sample-refresh-token",
                          "scope": "library:read library:write offline_access"
                        }
                    """.trimIndent()

                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                },
            )
            .build()

        val api = ComickApi(
            trackerId = TrackerManager.COMICK,
            baseClient = client,
            interceptor = mockk<ComickInterceptor>(relaxed = true),
            json = json,
        )

        val oauth = api.getAccessToken("auth-code-123")

        assertEquals("POST", capturedMethod)
        assertEquals("https://comick.dev/api/auth/oauth2/token", capturedUrl)
        assertEquals("authorization_code", capturedForm["grant_type"])
        assertEquals("ShrpogAUbwPIYroNDRnCazEHNZpxoRPT", capturedForm["client_id"])
        assertEquals("auth-code-123", capturedForm["code"])
        assertEquals("app.animetail:/comick-auth", capturedForm["redirect_uri"])
        assertEquals("https://api.comick.dev/integrations/v1", capturedForm["resource"])
        assertTrue("code_verifier" in capturedForm)

        assertEquals("sample-access-token", oauth.accessToken)
        assertEquals("sample-refresh-token", oauth.refreshToken)
        assertEquals(1800000000L, oauth.expiresAt)
        assertEquals("library:read library:write offline_access", oauth.scope)
    }

    @Test
    fun `userAgent identifies Animetail repository instead of Mihon`() {
        val ua = ComickApi.userAgent()

        assertTrue(ua.startsWith("Animetail/v"))
        assertTrue(ua.contains("https://github.com/Animetailapp/Animetail"))
        assertFalse(ua.contains("Mihon"))
        assertFalse(ua.contains("mihonapp"))
    }

    @Test
    fun `isComickCallback matches scheme and path only`() {
        assertTrue(ComickApi.isComickCallback("app.animetail", "/comick-auth"))
        assertFalse(ComickApi.isComickCallback("app.mihon", "/comick-auth"))
        assertFalse(ComickApi.isComickCallback("animetail", "/comick-auth"))
        assertFalse(ComickApi.isComickCallback("app.animetail", "/other"))
        assertFalse(ComickApi.isComickCallback(null, "/comick-auth"))
        assertFalse(ComickApi.isComickCallback("app.animetail", null))
    }

    @Test
    fun `searchAnime queries anime media_type and maps AnimeTrackSearch`() = runTest {
        var capturedUrl: String? = null
        var capturedMethod: String? = null
        val api = createAuthedApi { request ->
            capturedMethod = request.method
            capturedUrl = request.url.toString()
            jsonResponse(
                request,
                200,
                """
                {
                  "data": [
                    {
                      "hid": "aB7kP2xQ",
                      "title": "Example Anime",
                      "media_type": "anime",
                      "year": 2026,
                      "description": "Anime synopsis",
                      "status": 1,
                      "total_units": 12,
                      "bayesian_rating": 8.25,
                      "cover_url": "https://meo.comick.pictures/example-cover-s.jpg",
                      "country": "jp",
                      "url": "https://comick.dev/anime/example-anime"
                    }
                  ]
                }
                """.trimIndent(),
            )
        }

        val results = api.searchAnime("Example Anime")

        assertEquals("GET", capturedMethod)
        assertEquals(
            "https://api.comick.dev/integrations/v1/titles?q=Example%20Anime&media_type=anime&limit=20",
            capturedUrl,
        )
        assertEquals(1, results.size)
        val item = results.single()
        assertEquals("aB7kP2xQ".asHidToLong(), item.remote_id)
        assertEquals("Example Anime", item.title)
        assertEquals(12L, item.total_episodes)
        assertEquals(8.25, item.score)
        assertEquals("2026", item.start_date)
        assertEquals("Anime synopsis", item.summary)
        assertEquals("Airing", item.publishing_status)
        assertEquals("Anime", item.publishing_type)
        assertEquals("https://meo.comick.pictures/example-cover-s.jpg", item.cover_url)
        assertEquals("https://comick.dev/anime/example-anime", item.tracking_url)
    }

    @Test
    fun `getAnimeDetails returns match for anime, null for manga, and null on 404`() = runTest {
        var responseCode = 200
        var responseMediaType = "anime"

        val api = createAuthedApi { request ->
            if (responseCode == 404) {
                jsonResponse(request, 404, """{"error":"not_found"}""")
            } else {
                jsonResponse(
                    request,
                    200,
                    """
                    {
                      "data": {
                        "hid": "aB7kP2xQ",
                        "title": "Example Title",
                        "media_type": "$responseMediaType",
                        "year": 2024,
                        "description": null,
                        "status": 2,
                        "total_units": 24,
                        "bayesian_rating": null,
                        "cover_url": null,
                        "country": "jp",
                        "url": "https://comick.dev/anime/example-title"
                      }
                    }
                    """.trimIndent(),
                )
            }
        }

        val animeDetails = api.getAnimeDetails("aB7kP2xQ")
        assertEquals("Example Title", animeDetails?.title)
        assertEquals(24L, animeDetails?.total_episodes)
        assertEquals("Finished", animeDetails?.publishing_status)

        responseMediaType = "manga"
        assertNull(api.getAnimeDetails("aB7kP2xQ"))

        responseCode = 404
        assertNull(api.getAnimeDetails("aB7kP2xQ"))
    }

    @Test
    fun `findLibAnime parses numeric and non-numeric progress, decimal rating, total_units, and 404`() = runTest {
        var status = 200
        var progressNumber: String? = "3"
        var rating = "8.5"

        val api = createAuthedApi { request ->
            if (status == 404) {
                jsonResponse(request, 404, """{"error":"not_found"}""")
            } else {
                val numberJson = progressNumber?.let { "\"$it\"" } ?: "null"
                jsonResponse(
                    request,
                    200,
                    """
                    {
                      "data": {
                        "hid": "aB7kP2xQ",
                        "title": "Example Anime",
                        "media_type": "anime",
                        "total_units": 12,
                        "status": 1,
                        "rating": $rating,
                        "progress": {
                          "unit": "episode",
                          "hid": "rT4mN8vW",
                          "number": $numberJson,
                          "volume": null
                        }
                      }
                    }
                    """.trimIndent(),
                )
            }
        }

        val queryTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
        }

        val found = api.findLibAnime(queryTrack)
        assertEquals(Comick.WATCHING, found?.status)
        assertEquals(3.0, found?.last_episode_seen)
        assertEquals(12L, found?.total_episodes)
        assertEquals(8.5, found?.score)

        progressNumber = "SP1"
        val nonNumeric = api.findLibAnime(queryTrack)
        assertEquals(0.0, nonNumeric?.last_episode_seen)

        status = 404
        assertNull(api.findLibAnime(queryTrack))
    }

    @Test
    fun `addLibAnime sends PUT with progress number or null when 0`() = runTest {
        val requests = mutableListOf<Pair<String, String>>()
        val api = createAuthedApi { request ->
            requests += request.url.toString() to readBodyText(request)
            assertEquals("PUT", request.method)
            jsonResponse(request, 200, """{"data":{}}""")
        }

        val watchedTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            status = Comick.WATCHING
            last_episode_seen = 3.0
        }
        api.addLibAnime(watchedTrack)

        val unwatchedTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            status = Comick.PLAN_TO_WATCH
            last_episode_seen = 0.0
        }
        api.addLibAnime(unwatchedTrack)

        assertEquals(2, requests.size)
        assertEquals("https://api.comick.dev/integrations/v1/me/library/aB7kP2xQ", requests[0].first)
        val firstPayload = json.parseToJsonElement(requests[0].second).jsonObject
        assertEquals(1, firstPayload["status"]!!.jsonPrimitive.int)
        assertEquals("3", firstPayload["progress"]!!.jsonObject["number"]!!.jsonPrimitive.content)

        val secondPayload = json.parseToJsonElement(requests[1].second).jsonObject
        assertEquals(5, secondPayload["status"]!!.jsonPrimitive.int)
        assertEquals(JsonNull, secondPayload["progress"])
    }

    @Test
    fun `updateLibAnime omits fractional ratings and omits progress when zero`() = runTest {
        val payloads = mutableListOf<String>()
        val api = createAuthedApi { request ->
            assertEquals("PATCH", request.method)
            assertEquals("https://api.comick.dev/integrations/v1/me/library/aB7kP2xQ", request.url.toString())
            payloads += readBodyText(request)
            jsonResponse(request, 200, """{"data":{}}""")
        }

        val completedTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            status = Comick.COMPLETED
            score = 9.0
            last_episode_seen = 12.0
        }
        api.updateLibAnime(completedTrack)

        val clearedTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            status = Comick.PLAN_TO_WATCH
            score = 0.0
            last_episode_seen = 0.0
        }
        api.updateLibAnime(clearedTrack)

        val fractionalTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            status = Comick.WATCHING
            score = 8.5
            last_episode_seen = 12.0
        }
        api.updateLibAnime(fractionalTrack)

        val first = json.parseToJsonElement(payloads[0]).jsonObject
        assertEquals(9, first["rating"]!!.jsonPrimitive.int)
        assertEquals(2, first["status"]!!.jsonPrimitive.int)
        assertEquals("12", first["progress"]!!.jsonObject["number"]!!.jsonPrimitive.content)

        val second = json.parseToJsonElement(payloads[1]).jsonObject
        assertEquals(JsonNull, second["rating"])
        assertEquals(5, second["status"]!!.jsonPrimitive.int)
        assertFalse("progress" in second)

        val third = json.parseToJsonElement(payloads[2]).jsonObject
        assertFalse("rating" in third)
        assertEquals(1, third["status"]!!.jsonPrimitive.int)
        assertEquals("12", third["progress"]!!.jsonObject["number"]!!.jsonPrimitive.content)
    }

    @Test
    fun `deleteLibAnime sends DELETE to library hid endpoint`() = runTest {
        var capturedMethod: String? = null
        var capturedUrl: String? = null

        val api = createAuthedApi { request ->
            capturedMethod = request.method
            capturedUrl = request.url.toString()
            jsonResponse(request, 204, "")
        }

        val domainTrack = DomainAnimeTrack(
            id = 1L,
            animeId = 1L,
            trackerId = TrackerManager.COMICK,
            remoteId = "aB7kP2xQ".asHidToLong(),
            libraryId = null,
            title = "Example Anime",
            lastEpisodeSeen = 0.0,
            totalEpisodes = 12L,
            status = Comick.WATCHING,
            score = 0.0,
            remoteUrl = "https://comick.dev/anime/example-anime",
            startDate = 0L,
            finishDate = 0L,
            private = false,
        )
        api.deleteLibAnime(domainTrack)

        assertEquals("DELETE", capturedMethod)
        assertEquals("https://api.comick.dev/integrations/v1/me/library/aB7kP2xQ", capturedUrl)
    }

    @Test
    fun `displayScore preserves fractional scores and setRemoteScore ignores them`() = runTest {
        val methods = mutableListOf<String>()
        val comick = createComickTracker { request ->
            methods += request.method
            jsonResponse(request, 200, """{"data":{}}""")
        }

        val domainAnime = DomainAnimeTrack(
            id = 1L,
            animeId = 1L,
            trackerId = TrackerManager.COMICK,
            remoteId = "aB7kP2xQ".asHidToLong(),
            libraryId = null,
            title = "Example Anime",
            lastEpisodeSeen = 3.0,
            totalEpisodes = 12L,
            status = Comick.WATCHING,
            score = 8.5,
            remoteUrl = "https://comick.dev/anime/example-anime",
            startDate = 0L,
            finishDate = 0L,
            private = false,
        )
        val domainManga = DomainMangaTrack(
            id = 1L,
            mangaId = 1L,
            trackerId = TrackerManager.COMICK,
            remoteId = "aB7kP2xQ".asHidToLong(),
            libraryId = null,
            title = "Example Manga",
            lastChapterRead = 3.0,
            totalChapters = 12L,
            status = Comick.READING,
            score = 8.5,
            remoteUrl = "https://comick.dev/comic/example-manga",
            startDate = 0L,
            finishDate = 0L,
            private = false,
        )

        assertEquals("8.5", comick.displayScore(domainAnime))
        assertEquals("8.5", comick.displayScore(domainManga))
        assertEquals("8", comick.displayScore(domainAnime.copy(score = 8.0)))
        assertEquals("0", comick.displayScore(domainManga.copy(score = 0.0)))

        val dbAnime = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            score = 8.5
        }
        val dbManga = MangaTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            score = 8.5
        }

        comick.setRemoteScore(dbAnime, "8.5")
        comick.setRemoteScore(dbManga, "8.5")

        assertEquals(8.5, dbAnime.score)
        assertEquals(8.5, dbManga.score)
        assertTrue(methods.isEmpty())
    }

    @Test
    fun `refresh updates remote fields while preserving local watching and reading dates`() = runTest {
        val comick = createComickTracker { request ->
            assertEquals("GET", request.method)
            jsonResponse(
                request,
                200,
                """
                {
                  "data": {
                    "hid": "aB7kP2xQ",
                    "title": "Example Title",
                    "total_units": 24,
                    "status": 2,
                    "rating": 8.5,
                    "progress": {
                      "unit": "episode",
                      "hid": "rT4mN8vW",
                      "number": "24",
                      "volume": null
                    }
                  }
                }
                """.trimIndent(),
            )
        }

        val animeTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            started_watching_date = 1_700_000_000_000L
            finished_watching_date = 1_700_100_000_000L
        }
        comick.refresh(animeTrack)
        assertEquals(Comick.COMPLETED, animeTrack.status)
        assertEquals(8.5, animeTrack.score)
        assertEquals(24.0, animeTrack.last_episode_seen)
        assertEquals(24L, animeTrack.total_episodes)
        assertEquals(1_700_000_000_000L, animeTrack.started_watching_date)
        assertEquals(1_700_100_000_000L, animeTrack.finished_watching_date)

        val mangaTrack = MangaTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            started_reading_date = 1_600_000_000_000L
            finished_reading_date = 1_600_100_000_000L
        }
        comick.refresh(mangaTrack)
        assertEquals(Comick.COMPLETED, mangaTrack.status)
        assertEquals(8.5, mangaTrack.score)
        assertEquals(24.0, mangaTrack.last_chapter_read)
        assertEquals(1_600_000_000_000L, mangaTrack.started_reading_date)
        assertEquals(1_600_100_000_000L, mangaTrack.finished_reading_date)
    }

    @Test
    fun `bind imports existing remote entry without issuing a PATCH request`() = runTest {
        val methods = mutableListOf<String>()
        val comick = createComickTracker { request ->
            methods += request.method
            jsonResponse(
                request,
                200,
                """
                {
                  "data": {
                    "hid": "aB7kP2xQ",
                    "title": "Existing Entry",
                    "total_units": 12,
                    "status": 1,
                    "rating": 8.5,
                    "progress": {
                      "unit": "episode",
                      "hid": "rT4mN8vW",
                      "number": "SP1",
                      "volume": null
                    }
                  }
                }
                """.trimIndent(),
            )
        }

        val animeTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            started_watching_date = 1_700_000_000_000L
        }
        comick.bind(animeTrack, hasSeenEpisodes = true)

        assertEquals(Comick.WATCHING, animeTrack.status)
        assertEquals(8.5, animeTrack.score)
        assertEquals(0.0, animeTrack.last_episode_seen)
        assertEquals(12L, animeTrack.total_episodes)
        assertEquals(1_700_000_000_000L, animeTrack.started_watching_date)

        val mangaTrack = MangaTrack.create(TrackerManager.COMICK).apply {
            remote_id = "aB7kP2xQ".asHidToLong()
            started_reading_date = 1_600_000_000_000L
        }
        comick.bind(mangaTrack, hasReadChapters = true)

        assertEquals(Comick.WATCHING, mangaTrack.status)
        assertEquals(8.5, mangaTrack.score)
        assertEquals(0.0, mangaTrack.last_chapter_read)
        assertEquals(1_600_000_000_000L, mangaTrack.started_reading_date)
        assertEquals(listOf("GET", "GET"), methods)
    }

    @Test
    fun `buildScoreSelections preserves unlisted fractional selection without midpoint reset`() {
        val baseScores = (0..10).map(Int::toString)

        val (withFractional, fractionalIndex) = buildScoreSelections(baseScores, "8.5")
        assertEquals("8.5", withFractional[fractionalIndex])
        assertEquals(9, fractionalIndex)
        assertEquals("8", withFractional[fractionalIndex - 1])
        assertEquals("9", withFractional[fractionalIndex + 1])

        val (unchangedZero, zeroIndex) = buildScoreSelections(baseScores, "0")
        assertEquals(baseScores, unchangedZero)
        assertEquals(5, zeroIndex)

        val (unchangedSeven, sevenIndex) = buildScoreSelections(baseScores, "7")
        assertEquals(baseScores, unchangedSeven)
        assertEquals(7, sevenIndex)
    }

    @Test
    fun `setRemoteLastEpisodeSeen and ChapterRead send explicit null progress on deliberate reset`() = runTest {
        val payloads = mutableListOf<String>()
        val upsertAnimeTrack = mockk<UpsertAnimeTrack>(relaxed = true)
        val upsertMangaTrack = mockk<UpsertMangaTrack>(relaxed = true)
        val comick = createComickTracker(
            upsertMangaTrack = upsertMangaTrack,
            upsertAnimeTrack = upsertAnimeTrack,
        ) { request ->
            assertEquals("PATCH", request.method)
            payloads += readBodyText(request)
            jsonResponse(request, 200, """{"data":{}}""")
        }

        val animeResetTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            anime_id = 1L
            remote_id = "aB7kP2xQ".asHidToLong()
            title = "Example Anime"
            tracking_url = "https://comick.dev/anime/example"
            status = Comick.WATCHING
            last_episode_seen = 3.0
        }
        comick.setRemoteLastEpisodeSeen(animeResetTrack, 0)
        assertEquals(0.0, animeResetTrack.last_episode_seen)

        val mangaResetTrack = MangaTrack.create(TrackerManager.COMICK).apply {
            manga_id = 2L
            remote_id = "aB7kP2xQ".asHidToLong()
            title = "Example Manga"
            tracking_url = "https://comick.dev/comic/example"
            status = Comick.READING
            last_chapter_read = 5.0
        }
        comick.setRemoteLastChapterRead(mangaResetTrack, 0)
        assertEquals(0.0, mangaResetTrack.last_chapter_read)

        // Setting 0 when local progress is already 0 (e.g., remote "SP1") must omit progress
        val spAnimeTrack = AnimeTrack.create(TrackerManager.COMICK).apply {
            anime_id = 3L
            remote_id = "aB7kP2xQ".asHidToLong()
            title = "Special Anime"
            tracking_url = "https://comick.dev/anime/special"
            status = Comick.WATCHING
            last_episode_seen = 0.0
        }
        comick.setRemoteLastEpisodeSeen(spAnimeTrack, 0)

        assertEquals(3, payloads.size)
        val firstPayload = json.parseToJsonElement(payloads[0]).jsonObject
        val secondPayload = json.parseToJsonElement(payloads[1]).jsonObject
        val thirdPayload = json.parseToJsonElement(payloads[2]).jsonObject

        assertEquals(JsonNull, firstPayload["progress"])
        assertEquals(JsonNull, secondPayload["progress"])
        assertFalse("progress" in thirdPayload)
        coVerify(exactly = 2) { upsertAnimeTrack.await(any()) }
        coVerify(exactly = 1) { upsertMangaTrack.await(any()) }
    }

    private fun createComickTracker(
        upsertMangaTrack: UpsertMangaTrack = mockk(relaxed = true),
        upsertAnimeTrack: UpsertAnimeTrack = mockk(relaxed = true),
        handler: (okhttp3.Request) -> Response,
    ): Comick {
        val backingPrefs = mutableMapOf(
            Preference.privateKey("track_token_${TrackerManager.COMICK}") to json.encodeToString(
                ComickOAuth(
                    accessToken = "sample-access",
                    expiresAt = 4_000_000_000L,
                    refreshToken = "sample-refresh",
                    scope = "library:read library:write offline_access",
                ),
            ),
        )
        val trackPreferences = createTrackPreferences(backingPrefs)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain -> handler(chain.request()) }
            .build()
        val deps = TrackerDependencies(
            context = mockk<Context>(relaxed = true),
            trackPreferences = trackPreferences,
            networkHelper = lazy {
                mockk<NetworkHelper> {
                    every { this@mockk.client } returns client
                }
            },
            addMangaTracks = lazy { mockk(relaxed = true) },
            upsertMangaTrack = lazy { upsertMangaTrack },
            addAnimeTracks = lazy { mockk(relaxed = true) },
            upsertAnimeTrack = lazy { upsertAnimeTrack },
        )
        return Comick(deps, json)
    }

    private fun createTrackPreferences(backingMap: MutableMap<String, String>): TrackPreferences {
        val store = mockk<PreferenceStore>(relaxed = true)
        every { store.getString(any(), any()) } answers {
            val key = firstArg<String>()
            val default = secondArg<String>()
            object : Preference<String> {
                override fun key(): String = key
                override fun get(): String = backingMap[key] ?: default
                override fun isSet(): Boolean = key in backingMap
                override fun delete() {
                    backingMap.remove(key)
                }
                override fun defaultValue(): String = default
                override fun changes(): Flow<String> = flow { emit(get()) }
                override fun stateIn(scope: CoroutineScope): StateFlow<String> = MutableStateFlow(get())
                override fun set(value: String) {
                    backingMap[key] = value
                }
            }
        }
        every { store.getBoolean(any(), any()) } answers {
            val key = firstArg<String>()
            val default = secondArg<Boolean>()
            InMemoryPreferenceStore.InMemoryPreference(key, null, default)
        }
        return TrackPreferences(store)
    }

    private fun createAuthedApi(handler: (okhttp3.Request) -> Response): ComickApi {
        val interceptor = mockk<ComickInterceptor>()
        every { interceptor.intercept(any()) } answers {
            val chain = firstArg<Interceptor.Chain>()
            chain.proceed(chain.request())
        }

        val client = OkHttpClient.Builder()
            .addInterceptor { chain -> handler(chain.request()) }
            .build()

        return ComickApi(
            trackerId = TrackerManager.COMICK,
            baseClient = client,
            interceptor = interceptor,
            json = json,
        )
    }

    private fun jsonResponse(request: okhttp3.Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("HTTP $code")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()

    private fun readBodyText(request: okhttp3.Request): String {
        val buffer = Buffer()
        request.body?.writeTo(buffer)
        return buffer.readUtf8()
    }

    private fun readFormBody(body: FormBody): Map<String, String> =
        buildMap {
            for (i in 0 until body.size) {
                put(body.name(i), body.value(i))
            }
        }
}
