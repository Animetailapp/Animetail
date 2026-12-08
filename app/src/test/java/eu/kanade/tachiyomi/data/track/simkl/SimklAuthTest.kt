package eu.kanade.tachiyomi.data.track.simkl

import android.content.Context
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.tachiyomi.data.track.TrackerDependencies
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklOAuth
import eu.kanade.tachiyomi.network.NetworkHelper
import fi.iki.elonen.NanoHTTPD
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import java.io.IOException
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class SimklAuthTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `SimklOAuth detects legacy v1 tokens without refresh token`() {
        val v1 = json.decodeFromString<SimklOAuth>("""{"access_token":"legacy-v1-token"}""")
        assertTrue(v1.isLegacyV1())
        assertTrue(v1.isExpired(v1.createdAt))

        val v2 = SimklOAuth(
            accessToken = "access-v2-token",
            tokenType = "Bearer",
            expiresIn = 604_800L,
            refreshToken = "refresh-v2-token",
            scope = "media:read media:write",
            createdAt = 1_000_000L,
        )
        assertFalse(v2.isLegacyV1())
    }

    @Test
    fun `SimklOAuth expires 5 minutes before nominal expiration`() {
        val createdAt = 1_000_000_000L
        val oauth = SimklOAuth(
            accessToken = "access-v2-token",
            expiresIn = 3600L,
            refreshToken = "refresh-v2-token",
            createdAt = createdAt,
        )
        val exactExpiry = createdAt + 3600L * 1000L
        assertFalse(oauth.isExpired(nowMs = exactExpiry - 5 * 60 * 1000L - 1L))
        assertTrue(oauth.isExpired(nowMs = exactExpiry - 5 * 60 * 1000L))
    }

    @Test
    fun `SimklOAuth serialization round-trip preserves created_at`() {
        val oauth = SimklOAuth(
            accessToken = "access-v2-token",
            tokenType = "Bearer",
            expiresIn = 604_800L,
            refreshToken = "refresh-v2-token",
            scope = "media:read media:write",
            createdAt = 1_700_000_000_000L,
        )
        val decoded = json.decodeFromString<SimklOAuth>(json.encodeToString(oauth))
        assertEquals(oauth, decoded)
    }

    @Test
    fun `accessTokenRequest builds form-encoded OAuth2 PKCE request without client secret`() {
        val request = SimklApi.accessTokenRequest(code = "auth-code-123", verifier = "verifier-xyz")
        assertEquals("https://api.simkl.com/oauth2/token", request.url.toString())
        assertEquals(SimklApi.USER_AGENT, request.header("User-Agent"))

        val params = formParams(request.body as FormBody)
        assertEquals("authorization_code", params["grant_type"])
        assertEquals(SimklApi.CLIENT_ID, params["client_id"])
        assertEquals("auth-code-123", params["code"])
        assertEquals("animetail://simkl-auth", params["redirect_uri"])
        assertEquals("verifier-xyz", params["code_verifier"])
        assertNull(params["client_secret"])
    }

    @Test
    fun `refreshTokenRequest builds form-encoded OAuth2 refresh request without client secret`() {
        val request = SimklApi.refreshTokenRequest("refresh-token-abc")
        assertEquals("https://api.simkl.com/oauth2/token", request.url.toString())
        assertEquals(SimklApi.USER_AGENT, request.header("User-Agent"))

        val params = formParams(request.body as FormBody)
        assertEquals("refresh_token", params["grant_type"])
        assertEquals(SimklApi.CLIENT_ID, params["client_id"])
        assertEquals("refresh-token-abc", params["refresh_token"])
        assertNull(params["client_secret"])
    }

    @Test
    fun `interceptor attaches headers without refreshing when token is valid`() {
        val oauth = validOAuth("valid-access", "valid-refresh")
        val simkl = mockSimkl(oauth)
        val interceptor = SimklInterceptor(simkl, json)
        val seenPaths = mutableListOf<String>()
        var authHeader: String? = null
        var apiKeyHeader: String? = null
        var clientIdQuery: String? = null
        var appNameQuery: String? = null
        var appVersionQuery: String? = null

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    seenPaths += req.url.encodedPath
                    authHeader = req.header("Authorization")
                    apiKeyHeader = req.header("simkl-api-key")
                    clientIdQuery = req.url.queryParameter("client_id")
                    appNameQuery = req.url.queryParameter("app-name")
                    appVersionQuery = req.url.queryParameter("app-version")
                    okJson(req, "{}")
                },
            )
            .build()

        client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build()).execute().close()

        assertEquals(listOf("/users/settings"), seenPaths)
        assertEquals("Bearer valid-access", authHeader)
        assertEquals(SimklApi.CLIENT_ID, apiKeyHeader)
        assertEquals(SimklApi.CLIENT_ID, clientIdQuery)
        assertEquals(SimklApi.APP_NAME, appNameQuery)
        assertEquals(SimklApi.APP_VERSION, appVersionQuery)
        verify(exactly = 0) { simkl.saveToken(any()) }
        verify(exactly = 0) { simkl.logout() }
    }

    @Test
    fun `searchAnime and getAnimeDetails send user access token and app metadata`() = runTest {
        val simkl = mockSimkl(validOAuth("search-access", "search-refresh"))
        val interceptor = SimklInterceptor(simkl, json)
        data class ReceivedRequest(
            val path: String,
            val headers: Map<String, String>,
            val params: Map<String, String>,
        )
        val received = mutableListOf<ReceivedRequest>()
        val server = object : NanoHTTPD("127.0.0.1", 0) {
            override fun serve(session: IHTTPSession): Response {
                received += ReceivedRequest(
                    path = session.uri,
                    headers = session.headers.toMap(),
                    params = session.parms.toMap(),
                )
                val body = """
                    [
                      {
                        "ids": {"simkl_id": 123},
                        "title_romaji": null,
                        "title": "Frieren",
                        "ep_count": 28,
                        "poster": null,
                        "all_titles": null,
                        "url": "/anime/123",
                        "status": "ended",
                        "type": "anime",
                        "year": 2023
                      }
                    ]
                """.trimIndent()
                return newFixedLengthResponse(Response.Status.OK, "application/json", body)
            }
        }
        server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        try {
            val api = SimklApi(OkHttpClient(), interceptor, json, "http://127.0.0.1:${server.listeningPort}")
            val results = api.searchAnime("Frieren", "anime")
            val details = api.getAnimeDetails(123L)

            assertEquals(1, results.size)
            assertEquals("Frieren", details?.title)
            assertEquals(listOf("/search/anime", "/search/id"), received.map { it.path })
            received.forEach { req ->
                assertEquals("Bearer search-access", req.headers["authorization"])
                assertEquals(SimklApi.CLIENT_ID, req.headers["simkl-api-key"])
                assertEquals(SimklApi.USER_AGENT, req.headers["user-agent"])
                assertEquals(SimklApi.CLIENT_ID, req.params["client_id"])
                assertEquals(SimklApi.APP_NAME, req.params["app-name"])
                assertEquals(SimklApi.APP_VERSION, req.params["app-version"])
            }
        } finally {
            server.stop()
        }
    }

    @Test
    fun `interceptor refreshes expired token, preserves refresh token when omitted, and saves updated token`() {
        val expired = expiredOAuth("old-access", "keep-refresh")
        val simkl = mockSimkl(expired)
        val saved = mutableListOf<SimklOAuth?>()
        every { simkl.saveToken(captureNullable(saved)) } just runs

        val interceptor = SimklInterceptor(simkl, json)
        var sentApiAuth: String? = null

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    if (req.url.encodedPath == "/oauth2/token") {
                        return@Interceptor okJson(
                            req,
                            """{"access_token":"new-access","token_type":"Bearer","expires_in":604800}""",
                        )
                    }
                    sentApiAuth = req.header("Authorization")
                    okJson(req, "{}")
                },
            )
            .build()

        client.newCall(Request.Builder().url("https://api.simkl.com/sync/watched").build()).execute().close()

        assertEquals("Bearer new-access", sentApiAuth)
        val updated = saved.single()!!
        assertEquals("new-access", updated.accessToken)
        assertEquals("keep-refresh", updated.refreshToken)
        assertEquals(604_800L, updated.expiresIn)
        verify(exactly = 0) { simkl.logout() }
    }

    @Test
    fun `interceptor refreshes once and retries when API returns 401`() {
        val oauth = validOAuth("revoked-access", "valid-refresh")
        val simkl = mockSimkl(oauth)
        val interceptor = SimklInterceptor(simkl, json)
        val apiAuthHeaders = mutableListOf<List<String>>()
        val refreshCount = AtomicInteger(0)

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    if (req.url.encodedPath == "/oauth2/token") {
                        refreshCount.incrementAndGet()
                        return@Interceptor okJson(
                            req,
                            """{"access_token":"fresh-access","expires_in":604800,"refresh_token":"valid-refresh"}""",
                        )
                    }
                    apiAuthHeaders += req.headers("Authorization")
                    if (req.header("Authorization") == "Bearer revoked-access") {
                        jsonResponse(req, 401, """{"error":"invalid_token"}""")
                    } else {
                        okJson(req, """{"ok":true}""")
                    }
                },
            )
            .build()

        val code = client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build())
            .execute()
            .use { it.code }

        assertEquals(200, code)
        assertEquals(1, refreshCount.get())
        assertEquals(
            listOf(listOf("Bearer revoked-access"), listOf("Bearer fresh-access")),
            apiAuthHeaders,
        )
    }

    @Test
    fun `concurrent requests with expired token trigger only one refresh`() {
        val expired = expiredOAuth("old-access", "valid-refresh")
        val simkl = mockSimkl(expired)
        val interceptor = SimklInterceptor(simkl, json)
        val bothEntered = CountDownLatch(2)
        val refreshCount = AtomicInteger(0)
        val apiAuthHeaders = mutableListOf<String?>()

        val client = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    bothEntered.countDown()
                    assertTrue(bothEntered.await(5, TimeUnit.SECONDS))
                    chain.proceed(chain.request())
                },
            )
            .addInterceptor(interceptor)
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    if (req.url.encodedPath == "/oauth2/token") {
                        refreshCount.incrementAndGet()
                        Thread.sleep(50)
                        return@Interceptor okJson(
                            req,
                            """{"access_token":"concurrent-new-access","expires_in":604800,"refresh_token":"valid-refresh"}""",
                        )
                    }
                    synchronized(apiAuthHeaders) {
                        apiAuthHeaders += req.header("Authorization")
                    }
                    okJson(req, "{}")
                },
            )
            .build()

        val pool = Executors.newFixedThreadPool(2)
        try {
            val call = Callable {
                client.newCall(Request.Builder().url("https://api.simkl.com/sync/watched").build())
                    .execute()
                    .use { it.code }
            }
            val futures = listOf(pool.submit(call), pool.submit(call))
            assertEquals(listOf(200, 200), futures.map { it.get(5, TimeUnit.SECONDS) })
        } finally {
            pool.shutdownNow()
        }

        assertEquals(1, refreshCount.get())
        assertEquals(listOf("Bearer concurrent-new-access", "Bearer concurrent-new-access"), apiAuthHeaders)
    }

    @Test
    fun `refresh returning 400 or 401 logs out and throws SimklTokenExpired`() {
        for (status in listOf(400, 401)) {
            val simkl = mockSimkl(expiredOAuth("old-access", "dead-refresh"))
            val interceptor = SimklInterceptor(simkl, json)
            val client = OkHttpClient.Builder()
                .addInterceptor(interceptor)
                .addInterceptor(Interceptor { chain -> jsonResponse(chain.request(), status, "{}") })
                .build()

            assertThrows<SimklTokenExpired> {
                client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build()).execute()
            }
            verify(exactly = 1) { simkl.logout() }
        }
    }

    @Test
    fun `legacy v1 token without refresh token logs out and throws SimklTokenExpired`() {
        val legacyV1 = SimklOAuth(accessToken = "legacy-v1-token")
        val simkl = mockSimkl(legacyV1)
        val interceptor = SimklInterceptor(simkl, json)
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(Interceptor { chain -> okJson(chain.request(), "{}") })
            .build()

        assertThrows<SimklTokenExpired> {
            client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build()).execute()
        }
        verify(exactly = 1) { simkl.logout() }
    }

    @Test
    fun `transient 500 or IO error on refresh throws SimklTokenRefreshFailed without logging out`() {
        val simkl500 = mockSimkl(expiredOAuth("old-access", "valid-refresh"))
        val client500 = OkHttpClient.Builder()
            .addInterceptor(SimklInterceptor(simkl500, json))
            .addInterceptor(Interceptor { chain -> jsonResponse(chain.request(), 500, "{}") })
            .build()

        assertThrows<SimklTokenRefreshFailed> {
            client500.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build()).execute()
        }
        verify(exactly = 0) { simkl500.logout() }

        val simklIo = mockSimkl(expiredOAuth("old-access", "valid-refresh"))
        val clientIo = OkHttpClient.Builder()
            .addInterceptor(SimklInterceptor(simklIo, json))
            .addInterceptor(Interceptor { throw IOException("Network timeout") })
            .build()

        assertThrows<SimklTokenRefreshFailed> {
            clientIo.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build()).execute()
        }
        verify(exactly = 0) { simklIo.logout() }
    }

    @Test
    fun `stale refresh completion after logout via newAuth(null) does not resurrect session`() {
        val expired = expiredOAuth("old-access", "old-refresh")
        val simkl = mockSimkl(expired)
        val saved = mutableListOf<SimklOAuth?>()
        every { simkl.saveToken(captureNullable(saved)) } just runs

        val interceptor = SimklInterceptor(simkl, json)
        val refreshStarted = CountDownLatch(1)
        val releaseRefresh = CountDownLatch(1)

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    if (req.url.encodedPath == "/oauth2/token") {
                        refreshStarted.countDown()
                        assertTrue(releaseRefresh.await(5, TimeUnit.SECONDS))
                        return@Interceptor okJson(
                            req,
                            """{"access_token":"resurrected-access","expires_in":604800,"refresh_token":"old-refresh"}""",
                        )
                    }
                    okJson(req, "{}")
                },
            )
            .build()

        val pool = Executors.newSingleThreadExecutor()
        try {
            val future = pool.submit {
                client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build())
                    .execute()
                    .close()
            }
            assertTrue(refreshStarted.await(5, TimeUnit.SECONDS))

            interceptor.newAuth(null)
            releaseRefresh.countDown()

            val thrown = assertThrows<java.util.concurrent.ExecutionException> {
                future.get(5, TimeUnit.SECONDS)
            }
            assertTrue(thrown.cause is IOException)
            assertEquals(listOf<SimklOAuth?>(null), saved)

            assertThrows<IOException> {
                client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build()).execute()
            }
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `stale refresh completion after replacement login does not overwrite replacement session`() {
        val expired = expiredOAuth("old-access", "old-refresh")
        val replacement = validOAuth("replacement-access", "replacement-refresh")
        val simkl = mockSimkl(expired)
        val saved = mutableListOf<SimklOAuth?>()
        every { simkl.saveToken(captureNullable(saved)) } just runs

        val interceptor = SimklInterceptor(simkl, json)
        val refreshStarted = CountDownLatch(1)
        val releaseRefresh = CountDownLatch(1)
        val apiAuthHeaders = mutableListOf<String?>()

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    if (req.url.encodedPath == "/oauth2/token") {
                        refreshStarted.countDown()
                        assertTrue(releaseRefresh.await(5, TimeUnit.SECONDS))
                        return@Interceptor okJson(
                            req,
                            """{"access_token":"stale-access","expires_in":604800,"refresh_token":"old-refresh"}""",
                        )
                    }
                    apiAuthHeaders += req.header("Authorization")
                    okJson(req, "{}")
                },
            )
            .build()

        val pool = Executors.newSingleThreadExecutor()
        try {
            val future = pool.submit {
                client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build())
                    .execute()
                    .close()
            }
            assertTrue(refreshStarted.await(5, TimeUnit.SECONDS))

            interceptor.newAuth(replacement)
            releaseRefresh.countDown()

            val thrown = assertThrows<java.util.concurrent.ExecutionException> {
                future.get(5, TimeUnit.SECONDS)
            }
            assertTrue(thrown.cause is IOException)
            assertEquals(listOf<SimklOAuth?>(replacement), saved)

            client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build())
                .execute()
                .close()
            assertEquals(listOf("Bearer replacement-access"), apiAuthHeaders)
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `stale refresh 401 failure after replacement login does not log out replacement session`() {
        val expired = expiredOAuth("old-access", "old-refresh")
        val replacement = validOAuth("replacement-access", "replacement-refresh")
        val simkl = mockSimkl(expired)
        val interceptor = SimklInterceptor(simkl, json)
        val refreshStarted = CountDownLatch(1)
        val releaseRefresh = CountDownLatch(1)
        val apiAuthHeaders = mutableListOf<String?>()

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    if (req.url.encodedPath == "/oauth2/token") {
                        refreshStarted.countDown()
                        assertTrue(releaseRefresh.await(5, TimeUnit.SECONDS))
                        return@Interceptor jsonResponse(req, 401, "{}")
                    }
                    apiAuthHeaders += req.header("Authorization")
                    okJson(req, "{}")
                },
            )
            .build()

        val pool = Executors.newSingleThreadExecutor()
        try {
            val future = pool.submit {
                client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build())
                    .execute()
                    .close()
            }
            assertTrue(refreshStarted.await(5, TimeUnit.SECONDS))

            interceptor.newAuth(replacement)
            releaseRefresh.countDown()

            val thrown = assertThrows<java.util.concurrent.ExecutionException> {
                future.get(5, TimeUnit.SECONDS)
            }
            assertTrue(thrown.cause is SimklTokenExpired)
            verify(exactly = 0) { simkl.logout() }

            client.newCall(Request.Builder().url("https://api.simkl.com/users/settings").build())
                .execute()
                .close()
            assertEquals(listOf("Bearer replacement-access"), apiAuthHeaders)
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `persisted PKCE verifier and state survive Simkl process restart and clear after login`() = runTest {
        val backingPrefs = mutableMapOf<String, String>()
        var tokenCodeVerifier: String? = null

        val mockHttpClient = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    when (req.url.encodedPath) {
                        "/oauth2/token" -> {
                            tokenCodeVerifier = formParams(req.body as FormBody)["code_verifier"]
                            okJson(
                                req,
                                """{"access_token":"sample-access","token_type":"Bearer","expires_in":604800,"refresh_token":"sample-refresh"}""",
                            )
                        }

                        "/users/settings" -> okJson(req, """{"account":{"id":4242}}""")

                        else -> error("Unexpected path: ${req.url.encodedPath}")
                    }
                },
            )
            .build()

        fun newSimklInstance(): Simkl {
            val deps = TrackerDependencies(
                context = mockk<Context>(relaxed = true),
                trackPreferences = createTrackPreferences(backingPrefs),
                networkHelper = lazy {
                    mockk<NetworkHelper> {
                        every { client } returns mockHttpClient
                    }
                },
                addMangaTracks = lazy { mockk(relaxed = true) },
                upsertMangaTrack = lazy { mockk(relaxed = true) },
                addAnimeTracks = lazy { mockk(relaxed = true) },
                upsertAnimeTrack = lazy { mockk(relaxed = true) },
            )
            return Simkl(deps, json)
        }

        val beforeRestart = newSimklInstance()
        val (challenge, state) = beforeRestart.createPendingOAuth()
        assertTrue(beforeRestart.verifyOAuthState(state))

        // Simulate Android killing and recreating the app process
        val afterRestart = newSimklInstance()
        assertTrue(afterRestart.verifyOAuthState(state))
        assertFalse(afterRestart.verifyOAuthState("wrong-state"))

        afterRestart.login("auth-code-xyz")

        assertFalse(tokenCodeVerifier.isNullOrBlank())
        val expectedChallenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(tokenCodeVerifier!!.toByteArray()),
        )
        assertEquals(challenge, expectedChallenge)
        assertTrue(afterRestart.isLoggedIn)
        assertEquals("4242", afterRestart.getUsername())
        assertEquals("sample-access", afterRestart.getPassword())
        assertFalse(afterRestart.verifyOAuthState(state))
        assertTrue(backingPrefs.keys.none { it.contains("track_oauth_") })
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

    private fun mockSimkl(oauth: SimklOAuth?): Simkl = mockk {
        every { restoreToken() } returns oauth
        every { saveToken(any()) } just runs
        every { logout() } just runs
    }

    private fun validOAuth(access: String, refresh: String) = SimklOAuth(
        accessToken = access,
        expiresIn = 604_800L,
        refreshToken = refresh,
        createdAt = System.currentTimeMillis(),
    )

    private fun expiredOAuth(access: String, refresh: String) = SimklOAuth(
        accessToken = access,
        expiresIn = 604_800L,
        refreshToken = refresh,
        createdAt = System.currentTimeMillis() - 700_000_000L,
    )

    private fun formParams(body: FormBody): Map<String, String> =
        (0 until body.size).associate { body.name(it) to body.value(it) }

    private fun okJson(request: Request, body: String): Response = jsonResponse(request, 200, body)

    private fun jsonResponse(request: Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
}
