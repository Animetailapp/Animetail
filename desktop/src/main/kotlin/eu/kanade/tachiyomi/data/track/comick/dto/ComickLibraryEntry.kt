package eu.kanade.tachiyomi.data.track.comick.dto

import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack
import eu.kanade.tachiyomi.data.track.comick.asHidToLong
import eu.kanade.tachiyomi.data.track.comick.fromApiListStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ComickLibraryEntry(
    val data: ComickLibraryEntryItem,
) {
    fun toTrack(trackerId: Long): MangaTrack {
        return MangaTrack.create(trackerId).apply {
            remote_id = data.hid.asHidToLong()
            title = data.title
            status = data.status.fromApiListStatus()
            last_chapter_read = data.progress?.number?.toDoubleOrNull() ?: 0.0
            score = data.rating ?: 0.0
        }
    }

    fun toAnimeTrack(trackerId: Long): AnimeTrack {
        return AnimeTrack.create(trackerId).apply {
            remote_id = data.hid.asHidToLong()
            title = data.title
            status = data.status.fromApiListStatus()
            last_episode_seen = data.progress?.number?.toDoubleOrNull() ?: 0.0
            total_episodes = data.totalUnits ?: 0L
            score = data.rating ?: 0.0
        }
    }
}

@Serializable
data class ComickLibraryEntryItem(
    val hid: String,
    val title: String,
    val status: Long,
    val progress: ComickLibraryEntryProgress? = null,
    val rating: Double? = null,
    @SerialName("total_units")
    val totalUnits: Long? = null,
)

@Serializable
data class ComickLibraryEntryProgress(
    val number: String? = null,
)
