package eu.kanade.tachiyomi.data.track.simkl

import eu.kanade.tachiyomi.data.track.simkl.SimklApi.Companion.CLIENT_ID
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklOAuth
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

class SimklInterceptor(
    private val simkl: Simkl,
    private val json: Json,
) : Interceptor {

    // Acquire refreshLock before stateLock if both are needed to avoid deadlocks.
    private val stateLock = Any()
    private val refreshLock = Any()

    /**
     * OAuth object used for authenticated requests. Guarded by [stateLock].
     */
    @Volatile
    private var oauth: SimklOAuth? = simkl.restoreToken()
    private var sessionGeneration: Long = 0L

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val (initialAuth, initialGeneration) = synchronized(stateLock) {
            val auth = oauth ?: throw IOException("Simkl: User is not authenticated")
            auth to sessionGeneration
        }

        val currentAuth = if (initialAuth.isExpired()) {
            refreshToken(chain, failedAccessToken = initialAuth.accessToken, expectedGeneration = initialGeneration)
        } else {
            initialAuth
        }

        val response = chain.proceed(authorizedRequest(originalRequest, currentAuth.accessToken))
        if (response.code != 401) {
            return response
        }

        response.close()
        val refreshed = refreshToken(
            chain,
            failedAccessToken = currentAuth.accessToken,
            expectedGeneration = initialGeneration,
        )
        return chain.proceed(authorizedRequest(originalRequest, refreshed.accessToken))
    }

    private fun authorizedRequest(request: Request, accessToken: String): Request {
        val url = request.url.newBuilder().apply {
            if (request.url.queryParameter("client_id") == null) {
                addQueryParameter("client_id", CLIENT_ID)
            }
            if (request.url.queryParameter("app-name") == null) {
                addQueryParameter("app-name", SimklApi.APP_NAME)
            }
            if (request.url.queryParameter("app-version") == null) {
                addQueryParameter("app-version", SimklApi.APP_VERSION)
            }
        }.build()
        return request.newBuilder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .header("simkl-api-key", CLIENT_ID)
            .header("User-Agent", SimklApi.USER_AGENT)
            .build()
    }

    fun newAuth(oauth: SimklOAuth?) {
        synchronized(stateLock) {
            this.oauth = oauth
            sessionGeneration++
            simkl.saveToken(oauth)
        }
    }

    private fun refreshToken(
        chain: Interceptor.Chain,
        failedAccessToken: String,
        expectedGeneration: Long,
    ): SimklOAuth = synchronized(refreshLock) refresh@{
        val refreshToken = synchronized(stateLock) {
            if (sessionGeneration != expectedGeneration) {
                throw IOException("Simkl: Authentication session changed")
            }
            val latest = oauth ?: throw IOException("Simkl: User is not authenticated")
            if (latest.accessToken != failedAccessToken && !latest.isExpired()) {
                return@refresh latest
            }

            latest.refreshToken?.takeIf { it.isNotBlank() } ?: run {
                if (sessionGeneration == expectedGeneration) {
                    oauth = null
                    sessionGeneration++
                    simkl.logout()
                }
                throw SimklTokenExpired()
            }
        }

        val response = try {
            chain.proceed(SimklApi.refreshTokenRequest(refreshToken))
        } catch (e: IOException) {
            throw SimklTokenRefreshFailed(e)
        }

        if (response.code == 400 || response.code == 401) {
            response.close()
            synchronized(stateLock) {
                if (sessionGeneration == expectedGeneration) {
                    oauth = null
                    sessionGeneration++
                    simkl.logout()
                }
            }
            throw SimklTokenExpired()
        }

        if (!response.isSuccessful) {
            response.close()
            throw SimklTokenRefreshFailed()
        }

        val parsed = runCatching {
            response.use { with(json) { it.parseAs<SimklOAuth>() } }
        }.getOrElse { throw SimklTokenRefreshFailed(it) }

        val updated = parsed.copy(
            refreshToken = parsed.refreshToken?.takeIf { it.isNotBlank() } ?: refreshToken,
            createdAt = System.currentTimeMillis(),
        )
        synchronized(stateLock) {
            if (sessionGeneration != expectedGeneration) {
                throw IOException("Simkl: Authentication session changed during token refresh")
            }
            oauth = updated
            simkl.saveToken(updated)
        }
        updated
    }
}

class SimklTokenRefreshFailed(cause: Throwable? = null) :
    IOException("Simkl: Failed to refresh account token", cause)

class SimklTokenExpired : IOException("Simkl: Login has expired")
