package eu.kanade.tachiyomi.data.subtitle

import eu.kanade.tachiyomi.data.subtitle.SubtitleException.Reason
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class WyzieSubtitleProviderTest {

    private val server = MockWebServer()
    private var key = "wyzie-secret"
    private val provider by lazy {
        WyzieSubtitleProvider(OkHttpClient(), Json, "Animetail test", server.url("/")) { key }
    }
    private val query = SubtitleQuery("Frieren", null, 29, listOf("en", "pt-BR"))

    @BeforeEach
    fun beforeEach() = server.start()

    @AfterEach
    fun afterEach() = server.close()

    @Test
    fun `A pasted key is checked before it is used`() = runTest {
        server.enqueue(json("[]"))
        provider.checkKey("pasted-key")
        server.takeRequest().url.queryParameter("key") shouldBe "pasted-key"

        server.enqueue(json("""{"code":403,"message":"Invalid API key"}""", 403))
        shouldThrow<SubtitleException> { provider.checkKey("pasted-key") }.reason shouldBe Reason.INVALID_KEY
    }

    @Test
    fun `Only something that can be a key is taken from the clipboard`() {
        WyzieSubtitleProvider.keyIn(" wyzie-abc_123\n") shouldBe "wyzie-abc_123"
        listOf("", "short", "a copied sentence", "https://sub.wyzie.io/redeem", "me@example.com").forEach {
            WyzieSubtitleProvider.keyIn(it).shouldBeNull()
        }
    }

    @Test
    fun `Tracked anime is searched by its tracker id and episode alone`() = runTest {
        server.enqueue(json(RESULTS))

        val results = provider.search(query.copy(ids = AnimeIds(aniList = 154587, myAnimeList = 52991)))

        val url = server.takeRequest().url
        url.encodedPath shouldBe "/search"
        url.queryParameter("anilist") shouldBe "154587"
        url.queryParameter("mal").shouldBeNull()
        url.queryParameter("episode") shouldBe "29"
        url.queryParameter("season").shouldBeNull()
        url.queryParameter("language") shouldBe "en,pt-BR"
        url.queryParameter("key") shouldBe "wyzie-secret"
        results shouldContainExactly listOf(
            SubtitleResult(
                "Wyzie",
                "https://sub.wyzie.io/c/1?tok=a",
                "en",
                "Frieren.S02E01",
                true,
                false,
                "UTF-8",
                true,
            ),
            SubtitleResult("Wyzie", "https://sub.wyzie.io/c/2?tok=b", "pt-BR", "frieren.ass", false, true, null, true),
        )
    }

    @Test
    fun `Season is sent with a tracker id only when the user gave it`() = runTest {
        repeat(2) { server.enqueue(json("[]")) }
        val tracked = query.copy(season = 2, ids = AnimeIds(myAnimeList = 1))

        provider.search(tracked.copy(isSeasonGuessed = true))
        provider.search(tracked)

        server.takeRequest().url.queryParameter("season").shouldBeNull()
        server.takeRequest().url.queryParameter("season") shouldBe "2"
    }

    @Test
    fun `Untracked anime is searched by the show of the same title`() = runTest {
        server.enqueue(json(TITLES))
        server.enqueue(json(RESULTS))

        val results = provider.search(query)

        val lookup = server.takeRequest().url
        lookup.encodedPath shouldBe "/api/tmdb/search"
        lookup.queryParameter("q") shouldBe "Frieren"
        lookup.queryParameter("key").shouldBeNull()
        val url = server.takeRequest().url
        url.queryParameter("id") shouldBe "209867"
        url.queryParameter("season") shouldBe "1"
        url.queryParameter("episode") shouldBe "29"
        results.all { it.isExactMatch } shouldBe true
    }

    @Test
    fun `Title is used when the tracker id is unknown`() = runTest {
        server.enqueue(json("""{"code":404,"message":"Anime not found"}""", 404))
        server.enqueue(json(TITLES))
        server.enqueue(json(RESULTS))

        provider.search(query.copy(ids = AnimeIds(aniList = 1))).size shouldBe 2
    }

    @Test
    fun `Nothing found is not an error`() = runTest {
        server.enqueue(json(TITLES))
        server.enqueue(json("""{"code":404,"message":"No subtitles found"}""", 404))

        provider.search(query).shouldBeEmpty()
    }

    @ParameterizedTest
    @CsvSource(
        "401, API key required, INVALID_KEY",
        "403, Invalid API key, INVALID_KEY",
        "402, Balance exhausted, QUOTA",
        "429, Daily limit reached, QUOTA",
        "429, Slow down, RATE_LIMIT",
        "503, Down, UNAVAILABLE",
    )
    fun `Refusals are told apart and never hold the key`(code: Int, message: String, reason: Reason) = runTest {
        server.enqueue(json("""{"code":$code,"message":"$message"}""", code))

        val error = shouldThrow<SubtitleException> { provider.search(query.copy(ids = AnimeIds(aniList = 1))) }

        error.reason shouldBe reason
        error.stackTraceToString() shouldNotContain key
    }

    @Test
    fun `Unexpected answer is an error of the provider`() = runTest {
        server.enqueue(json("<html>"))

        shouldThrow<SubtitleException> { provider.search(query) }.reason shouldBe Reason.UNAVAILABLE
    }

    @Test
    fun `File is downloaded from the result's link`() = runTest {
        server.enqueue(MockResponse(body = "1\r\n00:00:01,000 --> 00:00:02,000\r\nHi\r\n"))
        val result = SubtitleResult("Wyzie", server.url("/c/1?tok=a").toString(), "en", "")

        val subtitle = provider.download(result)

        server.takeRequest().url.queryParameter("tok") shouldBe "a"
        subtitle shouldBe DownloadedSubtitle("1\n00:00:01,000 --> 00:00:02,000\nHi\n", SubtitleFormat.SRT)
    }

    @Test
    fun `Links to other sites are not followed`() = runTest {
        val result = SubtitleResult("Wyzie", "https://example.com/1", "en", "")

        shouldThrow<SubtitleException> { provider.download(result) }.reason shouldBe Reason.UNAVAILABLE
        server.requestCount shouldBe 0
    }

    @Test
    fun `File that isn't a subtitle is refused`() = runTest {
        server.enqueue(MockResponse(body = "PK binary"))
        val result = SubtitleResult("Wyzie", server.url("/c/1").toString(), "en", "")

        shouldThrow<SubtitleException> { provider.download(result) }.reason shouldBe Reason.UNREADABLE_FILE
    }

    private fun json(body: String, code: Int = 200) = MockResponse(code = code, body = body)

    private companion object {
        const val RESULTS = """[
            {"id":1,"url":"https://sub.wyzie.io/c/1?tok=a","format":"srt","encoding":"UTF-8","language":"en",
             "isHearingImpaired":true,"release":"Frieren.S02E01","fileName":null,"downloadCount":null,"ai":false},
            {"id":"b","url":"https://sub.wyzie.io/c/2?tok=b","format":"ass","encoding":null,"language":"pt-BR",
             "release":null,"fileName":"frieren.ass","machine":true},
            {"id":3,"language":"en"}
        ]"""
        const val TITLES = """{"results":[
            {"id":1,"mediaType":"movie","title":"Frieren","releaseYear":null},
            {"id":209867,"mediaType":"tv","title":"FRIEREN!","originalTitle":"葬送のフリーレン"},
            {"id":3,"mediaType":"tv","title":"Frieren Mini Anime"}
        ]}"""
    }
}
