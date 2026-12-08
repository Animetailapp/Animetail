package eu.kanade.tachiyomi.data.track.simkl

import android.graphics.Color
import android.net.Uri
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.data.track.BaseTracker
import eu.kanade.tachiyomi.data.track.TrackerDependencies
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklOAuth
import eu.kanade.tachiyomi.util.PkceUtil
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import java.io.IOException
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

@Inject
@SingleIn(AppScope::class)
class Simkl(
    dependencies: TrackerDependencies,
    private val json: Json,
) : BaseTracker(TrackerManager.SIMKL, "Simkl", dependencies),
    AnimeTracker {

    companion object {
        const val WATCHING = 1L
        const val COMPLETED = 2L
        const val ON_HOLD = 3L
        const val NOT_INTERESTING = 4L
        const val PLAN_TO_WATCH = 5L

        private val SCORE_LIST = IntRange(0, 10)
            .map(Int::toString)
            .toImmutableList()

        private const val SEARCH_ID_PREFIX = "id:"
    }

    private val interceptor by lazy { SimklInterceptor(this, json) }

    private val api by lazy { SimklApi(client, interceptor, json) }

    override fun getScoreList(): ImmutableList<String> = SCORE_LIST

    override fun displayScore(track: DomainAnimeTrack): String {
        return track.score.toInt().toString()
    }

    private suspend fun add(track: AnimeTrack): AnimeTrack {
        return api.addLibAnime(track)
    }

    override suspend fun update(track: AnimeTrack, didWatchEpisode: Boolean): AnimeTrack {
        if (track.status != COMPLETED) {
            if (didWatchEpisode) {
                if (track.last_episode_seen.toLong() == track.total_episodes && track.total_episodes > 0) {
                    track.status = COMPLETED
                } else {
                    track.status = WATCHING
                }
            }
        }

        return api.updateLibAnime(track)
    }

    override suspend fun bind(track: AnimeTrack, hasSeenEpisodes: Boolean): AnimeTrack {
        val remoteTrack = api.findLibAnime(track)
        return if (remoteTrack != null) {
            track.copyPersonalFrom(remoteTrack)
            track.library_id = remoteTrack.library_id

            if (track.status != COMPLETED) {
                track.status = if (hasSeenEpisodes) WATCHING else track.status
            }

            update(track)
        } else {
            // Set default fields if it's not found in the list
            track.status = if (hasSeenEpisodes) WATCHING else PLAN_TO_WATCH
            track.score = 0.0
            add(track)
        }
    }

    override suspend fun searchAnime(query: String): List<AnimeTrackSearch> {
        if (query.startsWith(SEARCH_ID_PREFIX)) {
            query.substringAfter(SEARCH_ID_PREFIX).trim().toLongOrNull()?.let { id ->
                return api.getAnimeDetails(id)?.let { listOf(it) } ?: emptyList()
            }
        }

        return api.searchAnime(query, "anime") +
            api.searchAnime(query, "tv") +
            api.searchAnime(query, "movie")
    }

    override suspend fun refresh(track: AnimeTrack): AnimeTrack {
        api.findLibAnime(track)?.let { remoteTrack ->
            track.copyPersonalFrom(remoteTrack)
            track.total_episodes = remoteTrack.total_episodes
        }
        return track
    }

    override fun getLogo() = R.drawable.ic_tracker_simkl

    override fun getLogoColor() = Color.rgb(0, 0, 0)

    override fun getStatusListAnime(): List<Long> {
        return listOf(WATCHING, COMPLETED, ON_HOLD, NOT_INTERESTING, PLAN_TO_WATCH)
    }

    override fun getStatusForAnime(status: Long): StringResource? = when (status) {
        WATCHING -> AYMR.strings.watching
        PLAN_TO_WATCH -> AYMR.strings.plan_to_watch
        COMPLETED -> MR.strings.completed
        ON_HOLD -> MR.strings.on_hold
        NOT_INTERESTING -> AYMR.strings.not_interesting
        else -> null
    }

    override fun getWatchingStatus(): Long = WATCHING

    override fun getRewatchingStatus(): Long = 0

    override fun getCompletionStatus(): Long = COMPLETED

    override suspend fun login(username: String, password: String) = login(password)

    suspend fun login(code: String) {
        val verifier = trackPreferences.trackOAuthCodeVerifier(this).get()
        try {
            if (verifier.isBlank()) {
                throw IOException("Simkl: Missing PKCE code verifier")
            }
            val oauth = api.accessToken(code, verifier)
            interceptor.newAuth(oauth)
            val user = api.getCurrentUser()
            saveCredentials(user.toString(), oauth.accessToken)
        } catch (e: Throwable) {
            logout()
        } finally {
            clearPendingOAuth()
        }
    }

    override suspend fun updateUserConfig() {
        val user = api.getCurrentUser()
        saveDisplayUsername(user.toString())
    }

    fun authUrl(): Uri {
        val (codeChallenge, state) = createPendingOAuth()
        return SimklApi.authUrl(codeChallenge = codeChallenge, state = state)
    }

    internal fun createPendingOAuth(): Pair<String, String> {
        val pkce = PkceUtil.generateS256Codes()
        val state = PkceUtil.generateCodeVerifier()
        trackPreferences.trackOAuthCodeVerifier(this).set(pkce.codeVerifier)
        trackPreferences.trackOAuthState(this).set(state)
        return pkce.codeChallenge to state
    }

    fun verifyOAuthState(state: String): Boolean {
        val savedState = trackPreferences.trackOAuthState(this).get()
        return savedState.isNotEmpty() && state == savedState
    }

    fun clearPendingOAuth() {
        trackPreferences.trackOAuthCodeVerifier(this).delete()
        trackPreferences.trackOAuthState(this).delete()
    }

    fun saveToken(oauth: SimklOAuth?) {
        if (oauth == null) {
            trackPreferences.trackToken(this).delete()
        } else {
            trackPreferences.trackToken(this).set(json.encodeToString(oauth))
        }
    }

    override suspend fun getAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata? {
        return api.getSimklAnimeMetadata(track)
    }

    override suspend fun getMangaMetadata(track: DomainMangaTrack): TrackMangaMetadata? {
        throw NotImplementedError("Not implemented.")
    }

    fun restoreToken(): SimklOAuth? {
        return try {
            json.decodeFromString<SimklOAuth>(trackPreferences.trackToken(this).get())
        } catch (e: Exception) {
            null
        }
    }

    override fun logout() {
        super.logout()
        trackPreferences.trackToken(this).delete()
        clearPendingOAuth()
        interceptor.newAuth(null)
    }
}
