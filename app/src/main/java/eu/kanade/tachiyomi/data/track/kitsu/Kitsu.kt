package eu.kanade.tachiyomi.data.track.kitsu

import android.graphics.Color
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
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
import eu.kanade.tachiyomi.data.track.kitsu.dto.KitsuOAuth
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import java.text.DecimalFormat
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

@Inject
@SingleIn(AppScope::class)
class Kitsu(
    dependencies: TrackerDependencies,
    private val json: Json,
) : BaseTracker(
    TrackerManager.KITSU,
    "Kitsu",
    dependencies,
),
    AnimeTracker,
    MangaTracker,
    DeletableMangaTracker,
    DeletableAnimeTracker {

    private data class RatingSystem(
        val name: String,
        val scoreList: List<String>,
        val twentyScale: List<Int>,
        /** Lowest score shown as each entry of [scoreList] after the unset one. */
        val displayFrom: List<Int> = twentyScale,
    ) {
        fun display(score: Double): String = scoreList[displayFrom.indexOfLast { it <= score } + 1]
    }

    companion object {
        const val READING = 1L
        const val WATCHING = 11L
        const val COMPLETED = 2L
        const val ON_HOLD = 3L
        const val DROPPED = 4L
        const val PLAN_TO_READ = 5L
        const val PLAN_TO_WATCH = 15L

        const val RATING_SIMPLE = "simple"
        const val RATING_REGULAR = "regular"
        const val RATING_ADVANCED = "advanced"

        private const val SEARCH_ID_PREFIX = "id:"
    }

    private val ratingSystems by lazy {
        mapOf(
            // Smileys
            RATING_SIMPLE to RatingSystem(
                name = RATING_SIMPLE,
                // Kitsu names its faces; a bare emoji is hard to tell apart from its neighbours
                scoreList = listOf(
                    "-",
                    "😡 ${context.stringResource(TLMR.strings.kitsu_rating_awful)}",
                    "😐 ${context.stringResource(TLMR.strings.kitsu_rating_meh)}",
                    "😊 ${context.stringResource(TLMR.strings.kitsu_rating_good)}",
                    "😀 ${context.stringResource(TLMR.strings.kitsu_rating_great)}",
                ),
                twentyScale = (2..20 step 6).toList(), // 2, 8, 14, 20
                // Kitsu shows scores rated on other scales with the face of their range: 2-5, 6-9, 10-15, 16-20
                displayFrom = listOf(2, 6, 10, 16),
            ),
            // DecimalFormatter is not thread safe, so new formatters for each map instead of extracted val attribute
            // to not incite reuse
            // Stars (0.5-5 step 0.5)
            RATING_REGULAR to RatingSystem(
                name = RATING_REGULAR,
                scoreList = (0..10).map { it / 2.0 }.map(DecimalFormat("0.#")::format).map { "$it ★" },
                twentyScale = (2..20 step 2).toList(), // 2, 4, ..., 18, 20
            ),
            // 10 point decimal (step 0.5, starting at 1) + 0 for our "not rated" placeholder
            RATING_ADVANCED to RatingSystem(
                name = RATING_ADVANCED,
                scoreList = listOf("0") + (2..20).map { it / 2.0 }.map(DecimalFormat("0.#")::format),
                twentyScale = (2..20).toList(), // 2, 3, ..., 19, 20
            ),
        )
    }

    override val supportsReadingDates: Boolean = true

    override val supportsPrivateTracking: Boolean = true

    private val interceptor by lazy { KitsuInterceptor(this, json) }

    private val api by lazy { KitsuApi(id, client, interceptor, json) }

    private val scorePreference by lazy { trackPreferences.kitsuScoreType }

    override fun getLogo() = R.drawable.ic_tracker_kitsu

    override fun getLogoColor() = Color.rgb(51, 37, 50)

    override fun getStatusListManga(): List<Long> {
        return listOf(READING, COMPLETED, ON_HOLD, DROPPED, PLAN_TO_READ)
    }

    override fun getStatusListAnime(): List<Long> {
        return listOf(WATCHING, PLAN_TO_WATCH, COMPLETED, ON_HOLD, DROPPED)
    }

    override fun getStatusForManga(status: Long): StringResource? = when (status) {
        READING -> AYMR.strings.currently_reading
        PLAN_TO_READ -> AYMR.strings.want_to_read
        COMPLETED -> MR.strings.completed
        ON_HOLD -> MR.strings.on_hold
        DROPPED -> MR.strings.dropped
        else -> null
    }

    override fun getStatusForAnime(status: Long): StringResource? = when (status) {
        WATCHING -> AYMR.strings.currently_watching
        PLAN_TO_WATCH -> AYMR.strings.want_to_watch
        COMPLETED -> MR.strings.completed
        ON_HOLD -> MR.strings.on_hold
        DROPPED -> MR.strings.dropped
        else -> null
    }

    override fun getReadingStatus(): Long = READING

    override fun getWatchingStatus(): Long = WATCHING

    override fun getRereadingStatus(): Long = -1

    override fun getRewatchingStatus(): Long = -1

    override fun getCompletionStatus(): Long = COMPLETED

    private fun getCurrentRatingSystem(): RatingSystem {
        val ratingSystem = scorePreference.get().lowercase()
        return ratingSystems[ratingSystem] ?: throw Exception("Unknown score type $ratingSystem")
    }

    override fun getScoreList(): List<String> = getCurrentRatingSystem().scoreList

    override fun get10PointScore(track: DomainMangaTrack): Double {
        // score is stored in Kitsu's native 2-20 scale
        return track.score / 2.0
    }

    override fun get10PointScore(track: DomainAnimeTrack): Double {
        // score is stored in Kitsu's native 2-20 scale
        return track.score / 2.0
    }

    override fun indexToScore(index: Int): Double {
        if (index == 0) return 0.0
        return getCurrentRatingSystem().twentyScale[index - 1].toDouble()
    }

    override fun displayScore(track: DomainMangaTrack): String {
        // Since Kitsu's valid score range is 2-20, unset values of -1.0 or 0.0 give the "unset" display score (- or 0).
        // Proper scores are "rounded down" to the nearest value of the scale (also what Kitsu's website does)
        return getCurrentRatingSystem().display(track.score)
    }

    override fun displayScore(track: DomainAnimeTrack): String {
        return getCurrentRatingSystem().display(track.score)
    }

    private suspend fun add(track: MangaTrack): MangaTrack {
        return api.addLibManga(track)
    }

    private suspend fun add(track: AnimeTrack): AnimeTrack {
        return api.addLibAnime(track)
    }

    override suspend fun update(track: MangaTrack, didReadChapter: Boolean): MangaTrack {
        if (track.status != COMPLETED) {
            if (didReadChapter) {
                if (track.last_chapter_read.toLong() == track.total_chapters && track.total_chapters > 0) {
                    track.status = COMPLETED
                    track.finished_reading_date = System.currentTimeMillis()
                } else {
                    track.status = READING
                    if (track.last_chapter_read == 1.0) {
                        track.started_reading_date = System.currentTimeMillis()
                    }
                }
            }
        }

        return api.updateLibManga(track)
    }

    override suspend fun update(track: AnimeTrack, didWatchEpisode: Boolean): AnimeTrack {
        if (track.status != COMPLETED) {
            if (didWatchEpisode) {
                if (track.last_episode_seen.toLong() == track.total_episodes && track.total_episodes > 0) {
                    track.status = COMPLETED
                    track.finished_watching_date = System.currentTimeMillis()
                } else {
                    track.status = WATCHING
                    if (track.last_episode_seen == 1.0) {
                        track.started_watching_date = System.currentTimeMillis()
                    }
                }
            }
        }

        return api.updateLibAnime(track)
    }

    override suspend fun delete(track: DomainMangaTrack) {
        api.removeLibManga(track)
    }

    override suspend fun delete(track: DomainAnimeTrack) {
        api.removeLibAnime(track)
    }

    override suspend fun bind(track: MangaTrack, hasReadChapters: Boolean): MangaTrack {
        val remoteTrack = api.findLibManga(track)
        return if (remoteTrack != null) {
            track.copyPersonalFrom(remoteTrack, copyRemotePrivate = false)
            track.remote_id = remoteTrack.remote_id
            track.library_id = remoteTrack.library_id

            if (track.status != COMPLETED) {
                track.status = if (hasReadChapters) READING else track.status
            }

            update(track)
        } else {
            track.status = if (hasReadChapters) READING else PLAN_TO_READ
            track.score = 0.0
            add(track)
        }
    }

    override suspend fun bind(track: AnimeTrack, hasSeenEpisodes: Boolean): AnimeTrack {
        val remoteTrack = api.findLibAnime(track)
        return if (remoteTrack != null) {
            track.copyPersonalFrom(remoteTrack, copyRemotePrivate = false)
            track.remote_id = remoteTrack.remote_id
            track.library_id = remoteTrack.library_id

            if (track.status != COMPLETED) {
                track.status = if (hasSeenEpisodes) WATCHING else track.status
            }

            update(track)
        } else {
            track.status = if (hasSeenEpisodes) WATCHING else PLAN_TO_WATCH
            track.score = 0.0
            add(track)
        }
    }

    override suspend fun searchManga(query: String): List<MangaTrackSearch> {
        if (query.startsWith(SEARCH_ID_PREFIX)) {
            query.substringAfter(SEARCH_ID_PREFIX).trim().let { id ->
                return api.getMangaDetails(id)?.let { listOf(it) } ?: emptyList()
            }
        }

        return api.search(query)
    }

    override suspend fun searchAnime(query: String): List<AnimeTrackSearch> {
        if (query.startsWith(SEARCH_ID_PREFIX)) {
            query.substringAfter(SEARCH_ID_PREFIX).trim().let { id ->
                return api.getAnimeDetails(id)?.let { listOf(it) } ?: emptyList()
            }
        }

        return api.searchAnime(query)
    }

    override suspend fun getMangaMetadata(track: DomainMangaTrack): TrackMangaMetadata {
        return api.getMangaMetadata(track)
    }
    override suspend fun getAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata? {
        return api.getAnimeMetadata(track)
    }

    override suspend fun refresh(track: MangaTrack): MangaTrack {
        val remoteTrack = api.findLibManga(track) ?: throw Exception("Could not find manga")
        track.copyPersonalFrom(remoteTrack)
        track.total_chapters = remoteTrack.total_chapters
        return track
    }

    override suspend fun refresh(track: AnimeTrack): AnimeTrack {
        val remoteTrack = api.findLibAnime(track) ?: throw Exception("Could not find anime")
        track.copyPersonalFrom(remoteTrack)
        track.total_episodes = remoteTrack.total_episodes
        return track
    }

    override suspend fun login(username: String, password: String) {
        val token = api.login(username, password)
        interceptor.newAuth(token)
        val currentUser = api.getCurrentUser()

        val ratingSystem = currentUser.ratingSystem
        if (ratingSystem.lowercase() in listOf(RATING_SIMPLE, RATING_REGULAR, RATING_ADVANCED)) {
            scorePreference.set(ratingSystem)
        } else {
            logcat(LogPriority.ERROR) { "Unsupported Kitsu score type: $ratingSystem" }
            scorePreference.set(RATING_ADVANCED)
        }
        saveDisplayUsername(currentUser.name)
        saveCredentials(username, currentUser.id)
    }

    override suspend fun updateUserConfig() {
        val currentUser = api.getCurrentUser()

        val ratingSystem = currentUser.ratingSystem
        if (ratingSystem.lowercase() in listOf(RATING_SIMPLE, RATING_REGULAR, RATING_ADVANCED)) {
            scorePreference.set(ratingSystem.lowercase())
        } else {
            logcat(LogPriority.ERROR) { "Unsupported Kitsu score type: $ratingSystem" }
            scorePreference.set(RATING_ADVANCED)
        }
        saveDisplayUsername(currentUser.name)
    }

    override fun logout() {
        super.logout()
        interceptor.newAuth(null)
    }

    fun saveToken(oauth: KitsuOAuth?) {
        trackPreferences.trackToken(this).set(json.encodeToString(oauth))
    }

    fun restoreToken(): KitsuOAuth? {
        return try {
            json.decodeFromString<KitsuOAuth>(trackPreferences.trackToken(this).get())
        } catch (_: Exception) {
            null
        }
    }
}
