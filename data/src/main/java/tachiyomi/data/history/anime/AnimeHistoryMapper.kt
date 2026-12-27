package tachiyomi.data.history.anime

import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.history.anime.model.AnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryEntry
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import java.util.Date

object AnimeHistoryMapper {
    fun mapAnimeHistory(
        id: Long,
        episodeId: Long,
        seenAt: Date?,
    ): AnimeHistory = AnimeHistory(
        id = id,
        episodeId = episodeId,
        seenAt = seenAt,
    )

    fun mapAnimeHistoryWithRelations(
        historyId: Long,
        animeId: Long,
        episodeId: Long,
        title: String,
        thumbnailUrl: String?,
        sourceId: Long,
        isFavorite: Boolean,
        coverLastModified: Long,
        episodeNumber: Double,
        seenAt: Date?,
    ): AnimeHistoryWithRelations = AnimeHistoryWithRelations(
        id = historyId,
        episodeId = episodeId,
        animeId = animeId,
        title = title,
        episodeNumber = episodeNumber,
        seenAt = seenAt,
        coverData = AnimeCover(
            animeId = animeId,
            sourceId = sourceId,
            isAnimeFavorite = isFavorite,
            url = thumbnailUrl,
            lastModified = coverLastModified,
        ),
    )

    fun mapAnimeHistoryEntry(
        historyId: Long,
        animeId: Long,
        episodeId: Long,
        title: String,
        thumbnailUrl: String?,
        sourceId: Long,
        isFavorite: Boolean,
        coverLastModified: Long,
        backgroundUrl: String?,
        backgroundLastModified: Long,
        episodeNumber: Double,
        episodeName: String,
        seenAt: Date?,
        episodeSeen: Boolean,
        lastSecondSeen: Long,
        totalSeconds: Long,
        previewUrl: String?,
        episodeFlags: Long,
    ): AnimeHistoryEntry = AnimeHistoryEntry(
        id = historyId,
        episodeId = episodeId,
        animeId = animeId,
        title = title,
        episodeNumber = episodeNumber,
        episodeName = episodeName,
        seenAt = seenAt ?: Date(0),
        episodeSeen = episodeSeen,
        lastSecondSeen = lastSecondSeen,
        totalSeconds = totalSeconds,
        coverData = AnimeCover(
            animeId = animeId,
            sourceId = sourceId,
            isAnimeFavorite = isFavorite,
            url = thumbnailUrl,
            lastModified = coverLastModified,
        ),
        backgroundUrl = backgroundUrl,
        backgroundLastModified = backgroundLastModified,
        previewUrl = previewUrl?.takeIf {
            it.isNotBlank() && episodeFlags and Anime.EPISODE_PREVIEWS_MASK == Anime.EPISODE_SHOW_PREVIEWS
        },
    )
}
