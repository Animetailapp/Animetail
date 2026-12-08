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

    /**
     * OAuth object used for authenticated requests.
     */
    @Volatile
    private var oauth: SimklOAuth? = simkl.restoreToken()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val initialAuth = oauth ?: throw IOException("Simkl: User is not authenticated")

        val currentAuth = if (initialAuth.isExpired()) {
            refreshToken(chain, failedAccessToken = initialAuth.accessToken)
        } else {
            initialAuth
        }

        val response = chain.proceed(authorizedRequest(originalRequest, currentAuth.accessToken))
        if (response.code != 401) {
            return response
        }

        response.close()
        val refreshed = refreshToken(chain, failedAccessToken = currentAuth.accessToken)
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
        this.oauth = oauth
        simkl.saveToken(oauth)
    }

    private fun refreshToken(chain: Interceptor.Chain, failedAccessToken: String): SimklOAuth = synchronized(this) {
        val latest = oauth ?: throw IOException("Simkl: User is not authenticated")
        if (latest.accessToken != failedAccessToken && !latest.isExpired()) {
            return@synchronized latest
        }

        val refreshToken = latest.refreshToken?.takeIf { it.isNotBlank() } ?: run {
            simkl.logout()
            throw SimklTokenExpired()
        }

        val response = try {
            chain.proceed(SimklApi.refreshTokenRequest(refreshToken))
        } catch (e: IOException) {
            throw SimklTokenRefreshFailed(e)
        }

        if (response.code == 400 || response.code == 401) {
            response.close()
            simkl.logout()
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
        newAuth(updated)
        return@synchronized updated
    }
}

class SimklTokenRefreshFailed(cause: Throwable? = null) :
    IOException("Simkl: Failed to refresh account token", cause)

class SimklTokenExpired : IOException("Simkl: Login has expired")
