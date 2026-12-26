package eu.kanade.tachiyomi.data.track.mangaupdates.dto

import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack
import eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdatesApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MUListItem(
    val series: MUSeries? = null,
    @SerialName("list_id")
    val listId: Long? = null,
    val status: MUStatus? = null,
    val priority: Int? = null,
) {
    fun copyTo(track: MangaTrack): MangaTrack {
        return track.apply {
            this.status = listId ?: MangaUpdatesApi.READING_LIST
            this.last_chapter_read = this@MUListItem.status?.chapter?.toDouble() ?: 0.0
        }
    }
}
