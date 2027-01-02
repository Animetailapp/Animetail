package eu.kanade.domain.history

import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.history.anime.model.AnimeHistoryEntry
import tachiyomi.domain.history.manga.model.MangaHistoryEntry

fun AnimeHistoryEntry.toHistoryEntry(sourceName: String): HistoryEntry = HistoryEntry(
    historyId = id,
    itemId = episodeId,
    titleId = animeId,
    title = title,
    sourceName = sourceName,
    number = episodeNumber,
    itemName = episodeName,
    viewedAt = seenAt.time,
    coverData = coverData,
    backdropData = backdropAnime(),
    isInLibrary = coverData.isAnimeFavorite,
    isSeen = episodeSeen,
    progress = if (!episodeSeen) HistoryProgress(lastSecondSeen, totalSeconds) else null,
    previewUrl = previewUrl,
)

// The background fetcher and its cache key take a whole Anime, so only the fields they read are filled in.
private fun AnimeHistoryEntry.backdropAnime(): Anime? {
    if (backgroundUrl.isNullOrBlank()) return null
    return Anime.create().copy(
        id = animeId,
        source = coverData.sourceId,
        favorite = coverData.isAnimeFavorite,
        thumbnailUrl = coverData.url,
        coverLastModified = coverData.lastModified,
        backgroundUrl = backgroundUrl,
        backgroundLastModified = backgroundLastModified,
    )
}

fun MangaHistoryEntry.toHistoryEntry(sourceName: String): HistoryEntry = HistoryEntry(
    historyId = id,
    itemId = chapterId,
    titleId = mangaId,
    title = title,
    sourceName = sourceName,
    number = chapterNumber,
    itemName = chapterName,
    viewedAt = readAt.time,
    coverData = coverData,
    backdropData = null,
    isInLibrary = coverData.isMangaFavorite,
    isSeen = chapterRead,
    progress = if (!chapterRead) HistoryProgress(lastPageRead, total = 0) else null,
)
