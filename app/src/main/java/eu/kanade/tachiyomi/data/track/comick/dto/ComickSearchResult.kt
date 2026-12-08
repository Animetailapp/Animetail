package eu.kanade.tachiyomi.data.track.comick.dto

import eu.kanade.tachiyomi.data.track.comick.asHidToLong
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ComickSearchResult(
    val data: List<ComickSearchItem>,
)

@Serializable
data class ComickTitleLookupResult(
    val data: ComickSearchItem,
)

@Serializable
data class ComickSearchItem(
    val hid: String,
    val title: String,
    @SerialName("media_type")
    val mediaType: String? = null,
    val year: Int?,
    val description: String?,
    val status: Int?,
    @SerialName("total_units")
    val totalUnits: Long? = null,
    @SerialName("bayesian_rating")
    val bayesianRating: Double?,
    @SerialName("cover_url")
    val coverUrl: String?,
    val country: String?,
    val url: String,
) {
    fun toTrackSearch(trackerId: Long): MangaTrackSearch {
        return MangaTrackSearch.create(trackerId).apply {
            remote_id = hid.asHidToLong()
            title = this@ComickSearchItem.title
            tracking_url = url
            summary = description.orEmpty()
            start_date = year?.toString().orEmpty()
            score = bayesianRating ?: -1.0
            cover_url = coverUrl.orEmpty()
            publishing_status = when (this@ComickSearchItem.status) {
                null -> ""
                1 -> "Ongoing"
                2 -> "Completed"
                3 -> "Cancelled"
                4 -> "Hiatus"
                else -> ""
            }
            publishing_type = when (country) {
                "kr" -> "Manhwa"
                "cn" -> "Manhua"
                "fr" -> "Manfra"
                else -> "Manga"
            }
        }
    }

    fun toAnimeTrackSearch(trackerId: Long): AnimeTrackSearch {
        return AnimeTrackSearch.create(trackerId).apply {
            remote_id = hid.asHidToLong()
            title = this@ComickSearchItem.title
            tracking_url = url
            summary = description.orEmpty()
            start_date = year?.toString().orEmpty()
            total_episodes = totalUnits ?: 0L
            score = bayesianRating ?: -1.0
            cover_url = coverUrl.orEmpty()
            publishing_status = when (this@ComickSearchItem.status) {
                null -> ""
                1 -> "Airing"
                2 -> "Finished"
                3 -> "Cancelled"
                4 -> "Hiatus"
                else -> ""
            }
            publishing_type = "Anime"
        }
    }
}
