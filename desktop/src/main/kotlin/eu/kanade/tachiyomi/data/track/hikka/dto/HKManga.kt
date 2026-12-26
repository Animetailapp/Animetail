package eu.kanade.tachiyomi.data.track.hikka.dto

import eu.kanade.tachiyomi.data.track.hikka.HikkaApi
import eu.kanade.tachiyomi.data.track.hikka.stringToNumber
import eu.kanade.tachiyomi.data.track.hikka.toTrackStatus
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Locale

@Serializable
data class HKManga(
    @SerialName("data_type")
    val dataType: String = "",
    @SerialName("title_original")
    val titleOriginal: String = "",
    @SerialName("media_type")
    val mediaType: String = "",
    @SerialName("title_ua")
    val titleUa: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    val chapters: Int? = null,
    val volumes: Int? = null,
    @SerialName("translated_ua")
    val translatedUa: Boolean = false,
    val status: String = "",
    val image: String = "",
    val year: Int? = null,
    @SerialName("scored_by")
    val scoredBy: Int = 0,
    val score: Double = 0.0,
    val slug: String = "",
    @SerialName("start_date")
    val startDate: Long? = null,
    val read: List<HKRead>? = emptyList(),
) {
    fun toTrack(trackerId: Long): MangaTrackSearch {
        return MangaTrackSearch.create(trackerId).apply {
            remote_id = stringToNumber(slug)
            title = titleUa ?: titleEn ?: titleOriginal
            total_chapters = chapters?.toLong() ?: 0L
            cover_url = image
            score = this@HKManga.score
            tracking_url = "${HikkaApi.BASE_URL}/manga/$slug"
            publishing_status = this@HKManga.status
            publishing_type = mediaType
            startDate?.takeIf { it != 0L }?.let {
                start_date = runCatching {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it * 1000L)
                }.getOrDefault("")
            }
            val progress = read?.firstOrNull()
            if (progress != null) {
                status = toTrackStatus(progress.status)
                last_chapter_read = progress.chapters.toDouble()
                score = progress.score.toDouble()
                started_reading_date = (progress.startDate ?: 0L) * 1000L
                finished_reading_date = (progress.endDate ?: 0L) * 1000L
            }
        }
    }

    fun toAnimeTrack(trackerId: Long): AnimeTrackSearch {
        return AnimeTrackSearch.create(trackerId).apply {
            remote_id = stringToNumber(slug)
            title = titleUa ?: titleEn ?: titleOriginal
            total_episodes = chapters?.toLong() ?: 0L
            cover_url = image
            score = this@HKManga.score
            tracking_url = "${HikkaApi.BASE_URL}/anime/$slug"
            publishing_status = this@HKManga.status
            publishing_type = mediaType
        }
    }
}
