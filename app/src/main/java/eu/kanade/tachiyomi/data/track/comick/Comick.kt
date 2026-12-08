package eu.kanade.tachiyomi.data.track.comick

import android.graphics.Color
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.track.anime.model.toDomainTrack
import eu.kanade.domain.track.manga.model.toDomainTrack
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.data.track.BaseTracker
import eu.kanade.tachiyomi.data.track.DeletableAnimeTracker
import eu.kanade.tachiyomi.data.track.DeletableMangaTracker
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.TrackerDependencies
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.comick.dto.ComickOAuth
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import kotlin.time.Clock
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainTrack

@Inject
@SingleIn(AppScope::class)
class Comick(
    dependencies: TrackerDependencies,
    private val json: Json,
) : BaseTracker(TrackerManager.COMICK, "Comick", dependencies),
    MangaTracker,
    AnimeTracker,
    DeletableMangaTracker,
    DeletableAnimeTracker {

    private val interceptor by lazy { ComickInterceptor(this, json) }
    private val api by lazy { ComickApi(id, client, interceptor, json) }

    override fun getLogo() = R.drawable.brand_comick

    override fun getLogoColor(): Int = Color.rgb(235, 107, 72)

    override suspend fun getMangaMetadata(track: DomainTrack): TrackMangaMetadata? = null

    override suspend fun getAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata? = null

    override fun getStatusListManga(): List<Long> {
        return listOf(READING, COMPLETED, ON_HOLD, DROPPED, PLAN_TO_READ)
    }

    override fun getStatusListAnime(): List<Long> {
        return listOf(WATCHING, COMPLETED, ON_HOLD, DROPPED, PLAN_TO_WATCH)
    }

    override fun getStatusForManga(status: Long): StringResource? = when (status) {
        READING -> MR.strings.reading
        COMPLETED -> MR.strings.completed
        ON_HOLD -> MR.strings.on_hold
        DROPPED -> MR.strings.dropped
        PLAN_TO_READ -> MR.strings.plan_to_read
        else -> null
    }

    override fun getStatusForAnime(status: Long): StringResource? = when (status) {
        WATCHING -> AYMR.strings.watching
        COMPLETED -> MR.strings.completed
        ON_HOLD -> MR.strings.on_hold
        DROPPED -> MR.strings.dropped
        PLAN_TO_WATCH -> AYMR.strings.plan_to_watch
        else -> null
    }

    override fun getReadingStatus(): Long = READING

    override fun getWatchingStatus(): Long = WATCHING

    override fun getRereadingStatus(): Long = -1L

    override fun getRewatchingStatus(): Long = -1L

    override fun getCompletionStatus(): Long = COMPLETED

    override fun getScoreList(): List<String> = IntRange(0, 10).map(Int::toString).toList()

    override fun indexToScore(index: Int): Double = if (index < 0) 0.0 else index.toDouble()

    override fun displayScore(track: DomainTrack): String = formatScore(track.score)

    override fun displayScore(track: DomainAnimeTrack): String = formatScore(track.score)

    override suspend fun setRemoteScore(track: MangaTrack, scoreString: String) {
        if (getScoreList().indexOf(scoreString) < 0) return
        super<MangaTracker>.setRemoteScore(track, scoreString)
    }

    override suspend fun setRemoteScore(track: AnimeTrack, scoreString: String) {
        if (getScoreList().indexOf(scoreString) < 0) return
        super<AnimeTracker>.setRemoteScore(track, scoreString)
    }

    override suspend fun setRemoteLastChapterRead(track: MangaTrack, chapterNumber: Int) {
        if (chapterNumber == 0 && track.last_chapter_read > 0.0) {
            track.last_chapter_read = 0.0
            withIOContext {
                try {
                    api.updateLibManga(track, clearProgress = true)
                    track.toDomainTrack(idRequired = false)?.let {
                        dependencies.upsertMangaTrack.value.await(it)
                    }
                } catch (e: Exception) {
                    logcat(LogPriority.ERROR, e) { "Failed to clear remote Comick progress id=${track.id}" }
                    withUIContext { dependencies.context.toast(e.message) }
                }
            }
            return
        }
        super<MangaTracker>.setRemoteLastChapterRead(track, chapterNumber)
    }

    override suspend fun setRemoteLastEpisodeSeen(track: AnimeTrack, episodeNumber: Int) {
        if (episodeNumber == 0 && track.last_episode_seen > 0.0) {
            track.last_episode_seen = 0.0
            withIOContext {
                try {
                    api.updateLibAnime(track, clearProgress = true)
                    track.toDomainTrack(idRequired = false)?.let {
                        dependencies.upsertAnimeTrack.value.await(it)
                    }
                } catch (e: Exception) {
                    logcat(LogPriority.ERROR, e) { "Failed to clear remote Comick progress id=${track.id}" }
                    withUIContext { dependencies.context.toast(e.message) }
                }
            }
            return
        }
        super<AnimeTracker>.setRemoteLastEpisodeSeen(track, episodeNumber)
    }

    private fun formatScore(score: Double): String =
        if (score % 1.0 == 0.0) {
            score.toInt().toString()
        } else {
            score.toBigDecimal().stripTrailingZeros().toPlainString()
        }

    private fun copyRemoteFields(target: MangaTrack, remote: MangaTrack) {
        target.last_chapter_read = remote.last_chapter_read
        target.score = remote.score
        target.status = remote.status
    }

    private fun copyRemoteFields(target: AnimeTrack, remote: AnimeTrack) {
        target.last_episode_seen = remote.last_episode_seen
        target.score = remote.score
        target.status = remote.status
        if (remote.total_episodes > 0) {
            target.total_episodes = remote.total_episodes
        }
    }

    override suspend fun update(
        track: MangaTrack,
        didReadChapter: Boolean,
    ): MangaTrack {
        if (track.status != COMPLETED && track.status != READING && didReadChapter) {
            track.status = READING
            if (track.last_chapter_read == 1.0) {
                track.started_reading_date = Clock.System.now().toEpochMilliseconds()
            }
        }

        return api.updateLibManga(track)
    }

    override suspend fun update(
        track: AnimeTrack,
        didWatchEpisode: Boolean,
    ): AnimeTrack {
        if (track.status != COMPLETED && didWatchEpisode) {
            if (track.total_episodes > 0 && track.last_episode_seen.toLong() == track.total_episodes) {
                track.status = COMPLETED
                track.finished_watching_date = Clock.System.now().toEpochMilliseconds()
            } else if (track.status != WATCHING) {
                track.status = WATCHING
                if (track.last_episode_seen == 1.0) {
                    track.started_watching_date = Clock.System.now().toEpochMilliseconds()
                }
            }
        }

        return api.updateLibAnime(track)
    }

    override suspend fun bind(
        track: MangaTrack,
        hasReadChapters: Boolean,
    ): MangaTrack {
        val remoteTrack = api.findLibManga(track)
        return if (remoteTrack != null) {
            copyRemoteFields(track, remoteTrack)
            track
        } else {
            track.status = if (hasReadChapters) READING else PLAN_TO_READ
            track.score = 0.0

            api.addLibManga(track)
        }
    }

    override suspend fun bind(
        track: AnimeTrack,
        hasSeenEpisodes: Boolean,
    ): AnimeTrack {
        val remoteTrack = api.findLibAnime(track)
        return if (remoteTrack != null) {
            copyRemoteFields(track, remoteTrack)
            track
        } else {
            track.status = if (hasSeenEpisodes) WATCHING else PLAN_TO_WATCH
            track.score = 0.0

            api.addLibAnime(track)
        }
    }

    override suspend fun searchManga(query: String): List<MangaTrackSearch> {
        if (query.startsWith(SEARCH_ID_PREFIX)) {
            query.substringAfter(SEARCH_ID_PREFIX).trim().let { hid ->
                return api.getMangaDetails(hid)?.let { listOf(it) } ?: emptyList()
            }
        }

        return api.search(query)
    }

    override suspend fun searchAnime(query: String): List<AnimeTrackSearch> {
        if (query.startsWith(SEARCH_ID_PREFIX)) {
            query.substringAfter(SEARCH_ID_PREFIX).trim().let { hid ->
                return api.getAnimeDetails(hid)?.let { listOf(it) } ?: emptyList()
            }
        }

        return api.searchAnime(query)
    }

    override suspend fun refresh(track: MangaTrack): MangaTrack {
        val remoteTrack = api.findLibManga(track) ?: throw Exception("Could not find manga")
        copyRemoteFields(track, remoteTrack)
        return track
    }

    override suspend fun refresh(track: AnimeTrack): AnimeTrack {
        val remoteTrack = api.findLibAnime(track) ?: throw Exception("Could not find anime")
        copyRemoteFields(track, remoteTrack)
        return track
    }

    override suspend fun login(username: String, password: String) = login(password)

    suspend fun login(code: String) {
        try {
            val oauth = api.getAccessToken(code)
            interceptor.setAuth(oauth)
            val currentUser = api.getCurrentUser()
            saveDisplayUsername(currentUser.username ?: currentUser.id)
            saveCredentials("user", oauth.accessToken)
        } catch (e: Exception) {
            logout()
            // gets shown by [TrackLoginActivity]
            if (e is ComickMissingScopesException) throw e
        }
    }

    override suspend fun updateUserConfig() {
        val currentUser = api.getCurrentUser()
        saveDisplayUsername(currentUser.username ?: currentUser.id)
    }

    fun saveToken(oauth: ComickOAuth?) {
        trackPreferences.trackToken(this).set(json.encodeToString(oauth))
    }

    fun restoreToken(): ComickOAuth? {
        return try {
            json.decodeFromString(trackPreferences.trackToken(this).get())
        } catch (_: Exception) {
            null
        }
    }

    fun verifyOAuthState(state: String): Boolean = api.verifyOAuthState(state)

    override fun logout() {
        super.logout()
        trackPreferences.trackToken(this).delete()
        interceptor.setAuth(null)
    }

    override suspend fun delete(track: DomainTrack) {
        api.deleteLibManga(track)
    }

    override suspend fun delete(track: DomainAnimeTrack) {
        api.deleteLibAnime(track)
    }

    companion object {
        const val READING = 1L
        const val WATCHING = READING
        const val COMPLETED = 2L
        const val ON_HOLD = 3L
        const val DROPPED = 4L
        const val PLAN_TO_READ = 5L
        const val PLAN_TO_WATCH = PLAN_TO_READ

        private const val SEARCH_ID_PREFIX = "id:"
    }
}
