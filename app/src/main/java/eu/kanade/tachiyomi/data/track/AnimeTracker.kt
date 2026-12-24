package eu.kanade.tachiyomi.data.track

import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.track.anime.model.toDomainTrack
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Credit
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.util.system.toast
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack

interface AnimeTracker : Tracker {

    // Common functions
    override fun getCompletionStatus(): Long

    override fun getScoreList(): List<String>

    fun indexToScore(index: Int): Double {
        return index.toDouble()
    }

    // Anime specific functions
    fun getStatusListAnime(): List<Long>

    fun getWatchingStatus(): Long

    fun getRewatchingStatus(): Long

    // TODO: Store all scores as 10 point in the future maybe?
    fun get10PointScore(track: DomainAnimeTrack): Double {
        return track.score
    }

    fun displayScore(track: DomainAnimeTrack): String

    suspend fun update(track: AnimeTrack, didWatchEpisode: Boolean = false): AnimeTrack

    suspend fun bind(track: AnimeTrack, hasSeenEpisodes: Boolean = false): AnimeTrack

    suspend fun searchAnime(query: String): List<AnimeTrackSearch>

    suspend fun refresh(track: AnimeTrack): AnimeTrack

    // TODO: move this to an interactor, and update all trackers based on common data
    // AM -->
    suspend fun register(item: AnimeTrack, anime: Anime) {
        item.anime_id = anime.id
        try {
            dependencies.addAnimeTracks.value.bind(this, item, anime)
        } catch (e: Throwable) {
            withUIContext { dependencies.context.toast(e.message) }
        }
    }
    // <-- AM

    suspend fun setRemoteAnimeStatus(track: AnimeTrack, status: Long) {
        track.status = status
        if (track.status == getCompletionStatus() && track.total_episodes != 0L) {
            track.last_episode_seen = track.total_episodes.toDouble()
        }
        updateRemote(track)
    }

    suspend fun setRemoteLastEpisodeSeen(track: AnimeTrack, episodeNumber: Int) {
        if (track.last_episode_seen == 0.0 &&
            track.last_episode_seen < episodeNumber &&
            track.status != getRewatchingStatus()
        ) {
            track.status = getWatchingStatus()
        }
        track.last_episode_seen = episodeNumber.toDouble()
        if (track.total_episodes != 0L && track.last_episode_seen.toLong() == track.total_episodes) {
            track.status = getCompletionStatus()
            track.finished_watching_date = System.currentTimeMillis()
        }
        updateRemote(track)
    }

    suspend fun setRemoteScore(track: AnimeTrack, scoreString: String) {
        track.score = indexToScore(getScoreList().indexOf(scoreString))
        updateRemote(track)
    }

    suspend fun setRemoteStartDate(track: AnimeTrack, epochMillis: Long) {
        track.started_watching_date = epochMillis
        updateRemote(track)
    }

    suspend fun setRemoteFinishDate(track: AnimeTrack, epochMillis: Long) {
        track.finished_watching_date = epochMillis
        updateRemote(track)
    }

    suspend fun setRemotePrivate(track: AnimeTrack, private: Boolean) {
        track.private = private
        updateRemote(track)
    }

    override suspend fun getAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata? {
        throw NotImplementedError("Not implemented.")
    }

    /**
     * Fetch cast and staff credits for a given title.
     * Default implementation returns null. Trackers that can provide cast should override.
     *
     * @param title Title to lookup for credits (may be null).
     * @return List of [Credit] or null when not available.
     */
    suspend fun fetchCastByTitle(title: String?): List<Credit>? {
        return null
    }

    private suspend fun updateRemote(track: AnimeTrack): Unit = withIOContext {
        try {
            update(track)
            track.toDomainTrack(idRequired = false)?.let {
                dependencies.upsertAnimeTrack.value.await(it)
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to update remote track data id=${track.id}" }
            withUIContext { dependencies.context.toast(e.message) }
        }
    }

    fun getStatusForAnime(status: Long): StringResource?
}

/** Whether this service can track anime from [source]: some only cover the other kind of entry or their own server. */
fun Tracker.canTrack(source: AnimeSource): Boolean {
    return this is AnimeTracker && (this as? EnhancedAnimeTracker)?.accept(source) != false
}
