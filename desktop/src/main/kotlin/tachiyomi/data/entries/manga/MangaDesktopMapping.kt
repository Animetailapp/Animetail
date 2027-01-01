package tachiyomi.data.entries.manga

import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import tachiyomi.domain.entries.manga.model.Manga
import data.Manga as DbManga

internal fun DbManga.toDomainManga(extrasStore: DesktopExtrasStore? = null): Manga {
    val extras = extrasStore?.getEntryExtras(MediaType.MANGA, source_id, remote_url)
    val effectiveTitle = extras?.customTitle?.takeIf { it.isNotBlank() } ?: remote_title
    val effectiveAuthor = extras?.customAuthor?.takeIf { it.isNotBlank() } ?: remote_author
    val effectiveArtist = extras?.customArtist?.takeIf { it.isNotBlank() } ?: remote_artist
    val effectiveDescription = extras?.customDescription?.takeIf { it.isNotBlank() } ?: remote_description
    val effectiveGenres = extras?.customGenres ?: remote_genre.orEmpty()
    val effectiveLastUpdate = maxOf(state_chapter_last_update ?: 0L, extras?.lastUpdatedAt ?: 0L)
    return MangaMapper.mapManga(
        id = id,
        sourceId = source_id,
        remoteUrl = remote_url,
        remoteTitle = effectiveTitle,
        remoteAuthor = effectiveAuthor,
        remoteArtist = effectiveArtist,
        remoteDescription = effectiveDescription,
        remoteGenre = effectiveGenres,
        remoteStatus = remote_status,
        remoteCover = remote_cover,
        remoteUpdateStrategy = remote_update_strategy,
        remoteMemo = remote_memo,
        userFavoriteAt = user_favorite_at,
        userNotes = user_notes,
        userReaderFlags = user_reader_flags,
        userChapterFlags = user_chapter_flags,
        stateChapterLastUpdate = effectiveLastUpdate,
        stateChapterNextUpdate = state_chapter_next_update ?: 0L,
        stateChapterFetchInterval = state_chapter_fetch_interval,
        stateCoverLastModified = state_cover_last_modified,
        stateInitialized = state_initialized,
    )
}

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

internal fun Manga.toDesktopEntry(existing: MediaEntry? = null): MediaEntry = (
    existing ?: MediaEntry(
        id = if (id > 0L) id else 0L,
        mediaType = MediaType.MANGA,
        sourceId = source,
        url = url,
        title = ogTitle,
    )
    ).copy(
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
