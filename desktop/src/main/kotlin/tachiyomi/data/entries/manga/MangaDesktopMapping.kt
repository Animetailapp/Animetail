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
): Manga = Manga(
    id = id,
    source = sourceId,
    lastUpdate = lastUpdatedAt,
    nextUpdate = 0L,
    fetchInterval = 0,
    favoriteAt = if (favorite) dateAdded else null,
    viewerFlags = viewerFlagsInt.toLong(),
    chapterFlags = 0L,
    coverLastModified = lastModifiedAt,
    url = url,
    ogTitle = effectiveTitle,
    ogArtist = effectiveArtist,
    ogAuthor = effectiveAuthor,
    ogDescription = effectiveDescription,
    ogGenre = effectiveGenres,
    ogStatus = status.toLong(),
    thumbnailUrl = thumbnailUrl,
    updateStrategy = UpdateStrategy.entries.getOrElse(updateStrategyInt) { UpdateStrategy.ALWAYS_UPDATE },
    initialized = initialized,
    notes = notes,
    memo = JsonObject.EMPTY,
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
