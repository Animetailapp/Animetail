package tachiyomi.data.entries.manga

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import tachiyomi.domain.entries.manga.model.Manga

internal fun MediaEntry.toDomainManga(
    updateStrategyInt: Int = 0,
    viewerFlagsInt: Int = 0,
): Manga = MangaMapper.mapManga(
    id = id,
    sourceId = sourceId,
    remoteUrl = url,
    remoteTitle = effectiveTitle,
    remoteAuthor = effectiveAuthor,
    remoteArtist = effectiveArtist,
    remoteDescription = effectiveDescription,
    remoteGenre = effectiveGenres,
    remoteStatus = status.toLong(),
    remoteCover = thumbnailUrl,
    remoteUpdateStrategy = UpdateStrategy.entries.getOrElse(updateStrategyInt) { UpdateStrategy.ALWAYS_UPDATE },
    remoteMemo = JsonObject.EMPTY,
    userFavoriteAt = if (favorite) dateAdded else null,
    userNotes = notes,
    userReaderFlags = viewerFlagsInt.toLong(),
    userChapterFlags = 0L,
    stateChapterLastUpdate = lastUpdatedAt,
    stateChapterNextUpdate = 0L,
    stateChapterFetchInterval = 0L,
    stateCoverLastModified = lastModifiedAt,
    stateInitialized = initialized,
)

internal fun Manga.toDesktopEntry(existing: MediaEntry? = null): MediaEntry = (existing ?: MediaEntry(
    id = if (id > 0L) id else 0L,
    mediaType = MediaType.MANGA,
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
    favorite = favoriteAt != null,
    dateAdded = favoriteAt ?: existing?.dateAdded ?: 0L,
    lastModifiedAt = coverLastModified,
    initialized = initialized,
    notes = notes,
    lastUpdatedAt = lastUpdate,
)
