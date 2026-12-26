package eu.kanade.tachiyomi.data.track.mangaupdates.dto

import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.util.lang.htmlDecode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MURecord(
    @SerialName("series_id")
    val seriesId: Long? = null,
    val title: String? = null,
    val url: String? = null,
    val description: String? = null,
    val image: MUImage? = null,
    val type: String? = null,
    val year: String? = null,
    @SerialName("bayesian_rating")
    val bayesianRating: Double? = null,
    @SerialName("rating_votes")
    val ratingVotes: Int? = null,
    @SerialName("latest_chapter")
    val latestChapter: Int? = null,
    val authors: List<MUAuthor> = emptyList(),
) {
    fun toTrackSearch(id: Long): MangaTrackSearch {
        return MangaTrackSearch.create(id).apply {
            remote_id = seriesId ?: 0L
            title = this@MURecord.title?.htmlDecode().orEmpty()
            total_chapters = 0
            cover_url = image?.url?.original.orEmpty()
            summary = description?.htmlDecode().orEmpty()
            tracking_url = this@MURecord.url.orEmpty()
            publishing_status = ""
            publishing_type = type.orEmpty()
            start_date = year.orEmpty()
            score = bayesianRating?.takeIf { it > 0 } ?: -1.0
            authors = this@MURecord.authors.filter { it.type == "Author" }.map { it.name }
            artists = this@MURecord.authors.filter { it.type == "Artist" }.map { it.name }
        }
    }
}
