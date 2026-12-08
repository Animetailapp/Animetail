package eu.kanade.tachiyomi.data.track.simkl.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SimklOAuth(
    @SerialName("access_token")
    val accessToken: String,
    @SerialName("token_type")
    val tokenType: String? = null,
    @SerialName("expires_in")
    val expiresIn: Long = 0L,
    @SerialName("refresh_token")
    val refreshToken: String? = null,
    val scope: String? = null,
    @SerialName("created_at")
    @EncodeDefault
    val createdAt: Long = System.currentTimeMillis(),
) {
    /** Auth v1 tokens stored only `access_token` with no `refresh_token`. */
    fun isLegacyV1(): Boolean = refreshToken.isNullOrBlank()

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (expiresIn <= 0L) return true
        return nowMs + EXPIRY_BUFFER_MS >= createdAt + expiresIn * 1000L
    }

    companion object {
        private const val EXPIRY_BUFFER_MS = 5L * 60L * 1000L
    }
}
