package eu.kanade.tachiyomi.data.track.hikka.dto

import eu.kanade.tachiyomi.data.track.hikka.HikkaApi
import eu.kanade.tachiyomi.data.track.hikka.stringToNumber
import eu.kanade.tachiyomi.data.track.hikka.toTrackStatus
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HKRead(
    val reference: String = "",
    val note: String? = null,
    val updated: Long = 0L,
    val created: Long = 0L,
    val status: String = "",
    val chapters: Int = 0,
    val volumes: Int = 0,
    val rereads: Int = 0,
    val score: Int = 0,
    @SerialName("start_date")
    val startDate: Long? = null,
    @SerialName("end_date")
    val endDate: Long? = null,
    val content: HKManga? = null,
) {
    fun toTrack(trackerId: Long): MangaTrackSearch {
        return MangaTrackSearch.create(trackerId).apply {
            val mangaContent = content
            if (mangaContent != null) {
                title = mangaContent.titleUa ?: mangaContent.titleEn ?: mangaContent.titleOriginal
                remote_id = stringToNumber(mangaContent.slug)
                library_id = stringToNumber(mangaContent.slug)
                total_chapters = mangaContent.chapters?.toLong() ?: 0L
                tracking_url = "${HikkaApi.BASE_URL}/manga/${mangaContent.slug}"
            }
            last_chapter_read = chapters.toDouble()
            score = this@HKRead.score.toDouble()
            status = toTrackStatus(this@HKRead.status)
            started_reading_date = (startDate ?: 0L) * 1000L
            finished_reading_date = (endDate ?: 0L) * 1000L
        }
    }

    fun toAnimeTrack(trackerId: Long): AnimeTrackSearch {
        return AnimeTrackSearch.create(trackerId).apply {
            val mangaContent = content
            if (mangaContent != null) {
                title = mangaContent.titleUa ?: mangaContent.titleEn ?: mangaContent.titleOriginal
                remote_id = stringToNumber(mangaContent.slug)
                library_id = stringToNumber(mangaContent.slug)
                total_episodes = mangaContent.chapters?.toLong() ?: 0L
                tracking_url = "${HikkaApi.BASE_URL}/anime/${mangaContent.slug}"
            }
            last_episode_seen = chapters.toDouble()
            score = this@HKRead.score.toDouble()
            status = toTrackStatus(this@HKRead.status)
            started_watching_date = (startDate ?: 0L) * 1000L
            finished_watching_date = (endDate ?: 0L) * 1000L
        }
    }
}
