package eu.kanade.tachiyomi.data.subtitle

import eu.kanade.tachiyomi.data.subtitle.SubtitleException.Reason
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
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

class OpenSubtitlesProviderTest {

    private val server = MockWebServer()
    private var credentials = OpenSubtitlesProvider.Credentials("os-key")
    private val provider by lazy {
        OpenSubtitlesProvider(OkHttpClient(), Json, "Animetail v1", server.url("/api/v1")) { credentials }
    }
    private val result = SubtitleResult("OpenSubtitles", "42", "en", "")

    @BeforeEach
    fun beforeEach() = server.start()

    @AfterEach
    fun afterEach() = server.close()

    @Test
    fun `Search sends sorted lowercase parameters and reads the results`() = runTest {
        server.enqueue(json(RESULTS))

        val results = provider.search(SubtitleQuery("Spy x Family", 2, 3, listOf("pt", "en")))

        val request = server.takeRequest()
        request.target shouldBe
            "/api/v1/subtitles?episode_number=3&languages=en,pt-br,pt-pt&query=spy+x+family&season_number=2"
        request.headers["Api-Key"] shouldBe "os-key"
        request.headers["User-Agent"] shouldBe "Animetail v1"
        results shouldContainExactly listOf(
            SubtitleResult("OpenSubtitles", "42", "en", "Spy.x.Family.S02E03", isExactMatch = true),
            SubtitleResult("OpenSubtitles", "43", "pt-BR", "other.srt", true, true, isExactMatch = false),
        )
    }

    @Test
    fun `Unknown season is left out of the search`() = runTest {
        server.enqueue(json("""{"data":[]}"""))

        provider.search(SubtitleQuery("One Piece", null, 1071, listOf("en")))

        server.takeRequest().target shouldBe "/api/v1/subtitles?episode_number=1071&languages=en&query=one+piece"
    }

    @Test
    fun `File is downloaded without an account, and the file server gets no key`() = runTest {
        server.enqueue(json("""{"link":"${server.url("/file")}","remaining":4}"""))
        server.enqueue(MockResponse(body = SRT))

        provider.download(result).format shouldBe SubtitleFormat.SRT

        val request = server.takeRequest()
        request.target shouldBe "/api/v1/download"
        request.headers["Authorization"].shouldBeNull()
        request.body!!.utf8() shouldBe """{"file_id":42,"sub_format":"srt"}"""
        server.takeRequest().headers["Api-Key"].shouldBeNull()
    }

    @Test
    fun `Redirect to another host does not carry the key`() = runTest {
        val other = MockWebServer().apply { start() }
        other.use {
            val elsewhere = other.url("/elsewhere").newBuilder().host("127.0.0.1").build()
            server.enqueue(MockResponse.Builder().code(302).addHeader("Location", elsewhere.toString()).build())
            other.enqueue(json("""{"data":[]}"""))

            OpenSubtitlesProvider(
                OkHttpClient(),
                Json,
                "Animetail v1",
                server.url("/api/v1").newBuilder().host("localhost").build(),
            ) { credentials }.search(SubtitleQuery("A", 1, 1, listOf("en")))

            other.takeRequest().headers["Api-Key"].shouldBeNull()
        }
    }

    @Test
    fun `Account is logged in once, and again when its token is refused`() = runTest {
        credentials = OpenSubtitlesProvider.Credentials("os-key", "user", "pass")
        server.enqueue(json("""{"token":"one"}"""))
        repeat(2) {
            server.enqueue(json("""{"link":"${server.url("/file")}"}"""))
            server.enqueue(MockResponse(body = SRT))
        }
        server.enqueue(json("{}", 401))
        server.enqueue(json("""{"token":"two"}"""))
        server.enqueue(json("""{"link":"${server.url("/file")}"}"""))
        server.enqueue(MockResponse(body = SRT))

        repeat(3) { provider.download(result) }

        val requests = List(server.requestCount) { server.takeRequest() }
        requests.map { it.target.substringAfterLast('/') } shouldContainExactly
            listOf("login", "download", "file", "download", "file", "download", "login", "download", "file")
        requests.first().body!!.utf8() shouldBe """{"username":"user","password":"pass"}"""
        requests.filter { it.target.endsWith("download") }.map { it.headers["Authorization"] } shouldContainExactly
            listOf("Bearer one", "Bearer one", "Bearer one", "Bearer two")
    }

    @ParameterizedTest
    @CsvSource("400, INVALID_LOGIN", "401, INVALID_LOGIN", "403, INVALID_KEY")
    fun `Refused login is reported`(code: Int, reason: Reason) = runTest {
        credentials = OpenSubtitlesProvider.Credentials("os-key", "user@example.com", "pass")
        server.enqueue(json("{}", code))

        shouldThrow<SubtitleException> { provider.download(result) }.reason shouldBe reason
        server.requestCount shouldBe 1
    }

    @ParameterizedTest
    @CsvSource("403, INVALID_KEY", "406, QUOTA", "429, RATE_LIMIT", "500, UNAVAILABLE")
    fun `Refused download is reported`(code: Int, reason: Reason) = runTest {
        server.enqueue(json("""{"message":"no"}""", code))

        shouldThrow<SubtitleException> { provider.download(result) }.reason shouldBe reason
    }

    private fun json(body: String, code: Int = 200) = MockResponse(code = code, body = body)

    private companion object {
        const val SRT = "1\n00:00:01,000 --> 00:00:02,000\nHi\n"
        const val RESULTS = """{"total_count":3,"data":[
            {"id":"1","attributes":{"language":"en","release":"Spy.x.Family.S02E03","hearing_impaired":false,
             "foreign_parts_only":false,"ai_translated":false,"machine_translated":false,"download_count":10,
             "feature_details":{"parent_title":"SPY x FAMILY","title":"Mission","season_number":2,"episode_number":3},
             "files":[{"file_id":42,"file_name":"a.srt"}]}},
            {"id":"2","attributes":{"language":"pt-BR","release":"","hearing_impaired":true,"ai_translated":true,
             "feature_details":{"parent_title":"Spy","season_number":2,"episode_number":3},
             "files":[{"file_id":43,"file_name":"other.srt"}]}},
            {"id":"3","attributes":{"language":"en","foreign_parts_only":true,"files":[{"file_id":44}]}},
            {"id":"4","attributes":{"language":"en","files":[]}}
        ]}"""
    }
}
