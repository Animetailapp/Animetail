package tachiyomi.domain.history.anime.model

import tachiyomi.domain.entries.anime.model.AnimeCover
import java.util.Date

/**
 * One watched episode in the history, with the playback state needed to resume it.
 *
 * Unlike [AnimeHistoryWithRelations], every episode of an anime is listed, not only the latest one.
 *
 * @property backgroundUrl the anime's hero artwork, when its source provides one.
 * @property previewUrl the episode's thumbnail, unless the anime hides them.
 */
data class AnimeHistoryEntry(
    val id: Long,
    val episodeId: Long,
    val animeId: Long,
    val title: String,
    val episodeNumber: Double,
    val episodeName: String,
    val seenAt: Date,
    val episodeSeen: Boolean,
    val lastSecondSeen: Long,
    val totalSeconds: Long,
    val coverData: AnimeCover,
    val backgroundUrl: String?,
    val backgroundLastModified: Long,
    val previewUrl: String?,
)
