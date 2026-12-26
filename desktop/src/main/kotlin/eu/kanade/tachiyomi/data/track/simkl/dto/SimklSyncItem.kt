package eu.kanade.tachiyomi.data.track.simkl.dto

import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.simkl.toTrackStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SimklSyncResult(
    val anime: List<SimklSyncItem>? = null,
    val tv: List<SimklSyncItem>? = null,
    val movies: List<SimklSyncItem>? = null,
) {
    fun getFromType(type: String): List<SimklSyncItem>? = when (type) {
        "anime" -> anime
        "tv", "shows" -> tv
        "movies" -> movies
        else -> null
    }
}

@Serializable
data class SimklSyncItem(
    val show: SimklSyncResultItem? = null,
    val movie: SimklSyncResultItem? = null,
    @SerialName("total_episodes_count")
    val totalEpisodesCount: Long? = null,
    @SerialName("watched_episodes_count")
    val watchedEpisodesCount: Double? = null,
    @SerialName("user_rating")
    val userRating: Int? = null,
) {
    fun toAnimeTrack(typeName: String, statusString: String): AnimeTrack? {
        val resultData = if (typeName == "movie") movie else show
        resultData ?: return null
        return AnimeTrack.create(TrackerManager.SIMKL).apply {
            title = resultData.title
            remote_id = resultData.ids.simkl
            if (typeName != "movie") {
                total_episodes = totalEpisodesCount ?: 0L
                last_episode_seen = watchedEpisodesCount ?: 0.0
            }
            score = userRating?.toDouble() ?: 0.0
            status = toTrackStatus(statusString)
        }
    }
}

@Serializable
data class SimklSyncResultItem(
    val title: String = "",
    val ids: SimklSyncItemIds = SimklSyncItemIds(),
)

@Serializable
data class SimklSyncItemIds(
    val simkl: Long = 0L,
)
