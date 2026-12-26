package eu.kanade.tachiyomi.data.track.simkl.dto

import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.simkl.SimklApi.Companion.POSTERS_URL
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SimklSearchResult(
    val ids: SimklSearchResultIds,
    @SerialName("title_romaji")
    val titleRomaji: String? = null,
    val title: String? = null,
    @SerialName("ep_count")
    val epCount: Long? = null,
    val poster: String? = null,
    @SerialName("all_titles")
    val allTitles: List<String>? = null,
    val url: String = "",
    val status: String? = null,
    val type: String? = null,
    val year: Int? = null,
) {
    fun toTrackSearch(fallbackType: String): AnimeTrackSearch {
        return AnimeTrackSearch.create(TrackerManager.SIMKL).apply {
            remote_id = ids.simklId
            title = titleRomaji ?: this@SimklSearchResult.title.orEmpty()
            total_episodes = epCount ?: 1L
            cover_url = poster?.let { "$POSTERS_URL${it}_m.webp" }.orEmpty()
            summary = allTitles?.joinToString("\n", prefix = "All titles:\n").orEmpty()
            tracking_url = url
            publishing_status = this@SimklSearchResult.status ?: "ended"
            publishing_type = type ?: fallbackType
            start_date = year?.toString().orEmpty()
        }
    }
}

@Serializable
data class SimklSearchResultIds(
    @SerialName("simkl_id")
    val simklId: Long,
)
