package tachiyomi.data.entries.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import dataanime.Animes
import eu.kanade.tachiyomi.animesource.model.AnimeUpdateStrategy
import eu.kanade.tachiyomi.animesource.model.FetchType
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import tachiyomi.domain.entries.anime.model.Anime

internal fun Animes.toDomainAnime(extrasStore: DesktopExtrasStore? = null): Anime {
    val extras = extrasStore?.getEntryExtras(MediaType.ANIME, source, url)
    val effectiveTitle = extras?.customTitle?.takeIf { it.isNotBlank() } ?: title
    val effectiveAuthor = extras?.customAuthor?.takeIf { it.isNotBlank() } ?: author
    val effectiveArtist = extras?.customArtist?.takeIf { it.isNotBlank() } ?: artist
    val effectiveDescription = extras?.customDescription?.takeIf { it.isNotBlank() } ?: description
    val effectiveGenres = extras?.customGenres ?: genre.orEmpty()
    val effectiveAudio = audio_language.ifBlank { extras?.audioLanguage.orEmpty() }
    val effectiveLastUpdate = maxOf(last_update ?: 0L, extras?.lastUpdatedAt ?: 0L)
    return AnimeMapper.mapAnime(
        id = _id,
        source = source,
        url = url,
        artist = effectiveArtist,
        author = effectiveAuthor,
        description = effectiveDescription,
        genre = effectiveGenres,
        title = effectiveTitle,
        status = status,
        thumbnailUrl = thumbnail_url,
        favorite = favorite,
        lastUpdate = effectiveLastUpdate,
        nextUpdate = next_update ?: 0L,
        initialized = initialized,
        viewerFlags = viewer,
        chapterFlags = episode_flags,
        coverLastModified = cover_last_modified,
        dateAdded = date_added,
        updateStrategy = update_strategy,
        calculateInterval = calculate_interval,
        lastModifiedAt = last_modified_at,
        favoriteModifiedAt = favorite_modified_at,
        version = version,
        isSyncing = is_syncing,
        fetchType = fetch_type,
        parentId = parent_id,
        seasonFlags = season_flags,
        seasonNumber = season_number,
        seasonSourceOrder = season_source_order,
        backgroundUrl = background_url,
        backgroundLastModified = background_last_modified,
        cast = cast,
        memo = memo,
        notes = notes,
        audioLanguage = effectiveAudio,
        originalLanguage = original_language,
        autoDownload = auto_download,
    )
}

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
