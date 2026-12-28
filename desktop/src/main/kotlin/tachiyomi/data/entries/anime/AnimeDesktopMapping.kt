package tachiyomi.data.entries.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.animesource.model.AnimeUpdateStrategy
import eu.kanade.tachiyomi.animesource.model.FetchType
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import tachiyomi.domain.entries.anime.model.Anime

internal fun MediaEntry.toDomainAnime(
    updateStrategyInt: Int = 0,
    viewerFlagsInt: Int = 0,
): Anime = AnimeMapper.mapAnime(
    id = id,
    source = sourceId,
    url = url,
    artist = effectiveArtist,
    author = effectiveAuthor,
    description = effectiveDescription,
    genre = effectiveGenres,
    title = effectiveTitle,
    status = status.toLong(),
    thumbnailUrl = thumbnailUrl,
    favorite = favorite,
    lastUpdate = lastUpdatedAt,
    nextUpdate = 0L,
    initialized = initialized,
    viewerFlags = viewerFlagsInt.toLong(),
    chapterFlags = 0L,
    coverLastModified = lastModifiedAt,
    dateAdded = dateAdded,
    updateStrategy = AnimeUpdateStrategy.entries.getOrElse(updateStrategyInt) { AnimeUpdateStrategy.ALWAYS_UPDATE },
    calculateInterval = 0L,
    lastModifiedAt = lastModifiedAt,
    favoriteModifiedAt = null,
    version = 0L,
    isSyncing = 0L,
    fetchType = runCatching { FetchType.valueOf(fetchType) }.getOrDefault(FetchType.Episodes),
    parentId = parentId,
    seasonFlags = 0L,
    seasonNumber = seasonNumber,
    seasonSourceOrder = 0L,
    backgroundUrl = backgroundUrl,
    backgroundLastModified = lastModifiedAt,
    cast = null,
    memo = JsonObject.EMPTY,
    notes = notes,
    audioLanguage = audioLanguage,
    originalLanguage = "",
    autoDownload = 0L,
)

internal fun Anime.toDesktopEntry(existing: MediaEntry? = null): MediaEntry = (existing ?: MediaEntry(
    id = if (id > 0L) id else 0L,
    mediaType = MediaType.ANIME,
    sourceId = source,
    url = url,
    title = ogTitle,
)).copy(
    sourceId = source,
    url = url,
    title = ogTitle,
    artist = ogArtist,
    author = ogAuthor,
    description = ogDescription,
    genres = ogGenre.orEmpty(),
    status = ogStatus.toInt(),
    thumbnailUrl = thumbnailUrl,
    backgroundUrl = backgroundUrl,
    favorite = favorite,
    dateAdded = dateAdded,
    lastModifiedAt = lastModifiedAt,
    initialized = initialized,
    notes = notes,
    fetchType = fetchType.name,
    parentId = parentId,
    seasonNumber = seasonNumber,
    audioLanguage = audioLanguage,
    lastUpdatedAt = lastUpdate,
)

internal fun DesktopDatabase.getAnimeStrategies(): Map<Long, Int> = getEntryUpdateStrategies()
internal fun DesktopDatabase.getAnimeViewerFlags(): Map<Long, Int> = getEntryViewerFlags()
