package com.animetail.desktop.data

import data.Chapter as DbChapter
import dataanime.Episodes as DbEpisode

fun DbEpisode.toEpisodeItem(): EpisodeItem = EpisodeItem(
    id = _id,
    animeId = anime_id,
    url = url,
    name = name,
    episodeNumber = episode_number,
    scanlator = scanlator,
    summary = summary,
    previewUrl = preview_url,
    seen = seen,
    bookmark = bookmark,
    fillermark = fillermark,
    lastSecondSeen = last_second_seen,
    totalSeconds = total_seconds,
    dateFetch = date_fetch,
    dateUpload = date_upload,
    dateUploadOverride = date_upload_override,
    sourceOrder = source_order,
)

fun DbChapter.toChapterItem(): ChapterItem = ChapterItem(
    id = id,
    mangaId = manga_id,
    url = remote_url,
    name = remote_name,
    chapterNumber = remote_chapter_number,
    scanlator = remote_scanlator,
    read = user_read,
    bookmark = user_bookmark,
    lastPageRead = user_last_page_read,
    dateFetch = state_date_fetch,
    dateUpload = remote_date_upload,
    dateUploadOverride = user_date_upload_override,
    sourceOrder = remote_order,
)

fun AndroidSqlDelightStore.getEpisodeItems(animeId: Long): List<EpisodeItem> =
    getEpisodesByAnimeId(animeId).map { it.toEpisodeItem() }

fun AndroidSqlDelightStore.getChapterItems(mangaId: Long): List<ChapterItem> =
    getChaptersByMangaId(mangaId).map { it.toChapterItem() }

fun AndroidSqlDelightStore.findLibraryDuplicateEntries(
    mediaType: MediaType,
    title: String,
    excludeId: Long,
    extrasStore: DesktopExtrasStore? = null,
): List<MediaEntry> = when (mediaType) {
    MediaType.ANIME -> getDuplicateLibraryAnime(excludeId, title).mapNotNull {
        getEntryById(it._id, MediaType.ANIME, extrasStore)
    }

    MediaType.MANGA -> getDuplicateLibraryManga(excludeId, title).mapNotNull {
        getEntryById(it.id, MediaType.MANGA, extrasStore)
    }
}

fun AndroidSqlDelightStore.updateEntryExtras(
    entry: MediaEntry,
    extrasStore: DesktopExtrasStore,
    transform: (EntryExtrasRecord) -> EntryExtrasRecord,
) {
    val current = extrasStore.getEntryExtras(entry.mediaType, entry.sourceId, entry.url)
        ?: EntryExtrasRecord(
            mediaType = entry.mediaType,
            sourceId = entry.sourceId,
            url = entry.url,
        )
    extrasStore.upsertEntryExtras(transform(current))
    triggerRefresh()
}

fun AndroidSqlDelightStore.updateCustomCover(
    entry: MediaEntry,
    customCoverPath: String?,
    extrasStore: DesktopExtrasStore,
) {
    updateEntryExtras(entry, extrasStore) { it.copy(customCoverPath = customCoverPath) }
}

fun AndroidSqlDelightStore.updateCustomBackground(
    entry: MediaEntry,
    customBackgroundPath: String?,
    extrasStore: DesktopExtrasStore,
) {
    updateEntryExtras(entry, extrasStore) { it.copy(customBackgroundPath = customBackgroundPath) }
}

fun AndroidSqlDelightStore.updateCustomMetadata(
    entry: MediaEntry,
    title: String?,
    author: String?,
    artist: String?,
    description: String?,
    genres: List<String>?,
    extrasStore: DesktopExtrasStore,
) {
    updateEntryExtras(entry, extrasStore) {
        it.copy(
            customTitle = title?.takeIf { s -> s.isNotBlank() },
            customAuthor = author?.takeIf { s -> s.isNotBlank() },
            customArtist = artist?.takeIf { s -> s.isNotBlank() },
            customDescription = description?.takeIf { s -> s.isNotBlank() },
            customGenres = genres,
        )
    }
}

fun AndroidSqlDelightStore.clearCustomMetadata(
    entry: MediaEntry,
    extrasStore: DesktopExtrasStore,
) {
    updateEntryExtras(entry, extrasStore) {
        it.copy(
            customTitle = null,
            customAuthor = null,
            customArtist = null,
            customDescription = null,
            customGenres = null,
        )
    }
}

fun AndroidSqlDelightStore.updateEntryPlayerPrefs(
    entry: MediaEntry,
    skipIntroLength: Int,
    audioLanguage: String,
    extrasStore: DesktopExtrasStore,
) {
    if (entry.mediaType == MediaType.ANIME) {
        updateEntryAudioLanguage(entry.sourceId, entry.url, audioLanguage)
    }
    updateEntryExtras(entry, extrasStore) {
        it.copy(skipIntroLength = skipIntroLength, audioLanguage = audioLanguage)
    }
}

fun AndroidSqlDelightStore.getEntryAiringTime(
    entry: MediaEntry,
    extrasStore: DesktopExtrasStore,
): EntryExtrasRecord? {
    val rec = extrasStore.getEntryExtras(entry.mediaType, entry.sourceId, entry.url) ?: return null
    if (rec.nextAiringEpisode <= 0 || rec.nextAiringTime <= 0L) return null
    return rec
}

fun AndroidSqlDelightStore.updateEntryAiringTime(
    entry: MediaEntry,
    nextEpisode: Int,
    airingTimeMillis: Long,
    extrasStore: DesktopExtrasStore,
) {
    updateEntryExtras(entry, extrasStore) {
        it.copy(nextAiringEpisode = nextEpisode, nextAiringTime = airingTimeMillis)
    }
}

fun AndroidSqlDelightStore.getAllAiringTimesByEntryId(
    mediaType: MediaType,
    extrasStore: DesktopExtrasStore,
): Map<Long, EntryExtrasRecord> {
    val airingByKey = extrasStore.getAllAiringTimes()
        .asSequence()
        .filter { it.mediaType == mediaType && it.nextAiringEpisode > 0 && it.nextAiringTime > 0L }
        .associateBy { it.sourceId to it.url }
    if (airingByKey.isEmpty()) return emptyMap()
    val result = HashMap<Long, EntryExtrasRecord>()
    when (mediaType) {
        MediaType.ANIME -> getAllAnimeRows().forEach { row ->
            airingByKey[row.source to row.url]?.let { result[row._id] = it }
        }

        MediaType.MANGA -> getAllMangaRows().forEach { row ->
            airingByKey[row.source_id to row.remote_url]?.let { result[row.id] = it }
        }
    }
    return result
}

fun AndroidSqlDelightStore.setFavoriteByEntry(entry: MediaEntry, favorite: Boolean) {
    setFavorite(entry.mediaType, entry.sourceId, entry.url, favorite, System.currentTimeMillis())
}

fun AndroidSqlDelightStore.updateNotesByEntry(entry: MediaEntry, notes: String) {
    updateEntryNotes(entry.mediaType, entry.sourceId, entry.url, notes, System.currentTimeMillis())
}

fun AndroidSqlDelightStore.upsertTrackForEntry(entry: MediaEntry, track: TrackItem) {
    val normalized = track.copy(entryId = entry.id, mediaType = entry.mediaType)
    when (entry.mediaType) {
        MediaType.ANIME -> upsertAnimeTrackByEntryId(normalized)
        MediaType.MANGA -> upsertMangaTrackByEntryId(normalized)
    }
}
