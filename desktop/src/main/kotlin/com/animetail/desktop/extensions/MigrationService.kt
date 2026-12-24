package com.animetail.desktop.extensions

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class MigrationFlags(
    val copyProgress: Boolean = true,
    val copyCategories: Boolean = true,
    val copyCustomCover: Boolean = true,
    val copyNotes: Boolean = true,
    val removeOriginal: Boolean = true,
)

data class MigrationCandidate(
    val source: DesktopSourceDescriptor,
    val entry: MediaEntry,
    val itemCount: Int,
)

class MigrationService(
    private val db: DesktopDatabase,
    private val extensionManager: ExtensionManager,
) {
    suspend fun searchCandidates(
        entry: MediaEntry,
        targetSources: List<DesktopSourceDescriptor>,
    ): List<MigrationCandidate> = withContext(Dispatchers.IO) {
        val query = entry.effectiveTitle.trim()
        if (query.isEmpty() || targetSources.isEmpty()) return@withContext emptyList()
        val semaphore = Semaphore(MAX_CONCURRENCY)
        val filteredSources = targetSources.filter {
            it.mediaType == entry.mediaType && it.id != entry.sourceId
        }
        coroutineScope {
            filteredSources.map { source ->
                async {
                    semaphore.withPermit {
                        runCatching {
                            val page = extensionManager.search(source, query, page = 1)
                            val match = page.entries.firstOrNull {
                                it.title.equals(query, ignoreCase = true)
                            } ?: page.entries.firstOrNull() ?: return@withPermit null
                            val count = if (entry.mediaType == MediaType.ANIME) {
                                runCatching { extensionManager.fetchEpisodes(match).size }.getOrDefault(0)
                            } else {
                                runCatching { extensionManager.fetchChapters(match).size }.getOrDefault(0)
                            }
                            MigrationCandidate(
                                source = source,
                                entry = match,
                                itemCount = count,
                            )
                        }.getOrNull()
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    suspend fun migrate(
        sourceEntry: MediaEntry,
        candidate: MigrationCandidate,
        flags: MigrationFlags,
    ): MediaEntry = withContext(Dispatchers.IO) {
        val details = runCatching { extensionManager.refreshEntryDetails(candidate.entry) }
            .getOrDefault(candidate.entry)
        val newEntryBase = details.copy(
            favorite = true,
            dateAdded = if (sourceEntry.dateAdded > 0L) sourceEntry.dateAdded else System.currentTimeMillis(),
            lastModifiedAt = System.currentTimeMillis(),
            notes = if (flags.copyNotes) sourceEntry.notes else details.notes,
            customCoverPath = if (flags.copyCustomCover) sourceEntry.customCoverPath else details.customCoverPath,
            customBackgroundPath = if (flags.copyCustomCover) {
                sourceEntry.customBackgroundPath
            } else {
                details.customBackgroundPath
            },
        )
        val newEntryId = db.upsertEntry(newEntryBase, notify = false)
        val targetEntry = db.getEntryById(newEntryId) ?: newEntryBase.copy(id = newEntryId)

        if (flags.copyCategories && sourceEntry.categoryIds.isNotEmpty()) {
            db.setEntryCategories(newEntryId, sourceEntry.categoryIds, notify = false)
        }
        if (flags.copyCustomCover && !sourceEntry.customCoverPath.isNullOrBlank()) {
            db.updateCustomCover(newEntryId, sourceEntry.customCoverPath)
        }
        if (flags.copyNotes && sourceEntry.notes.isNotBlank()) {
            db.updateEntryNotes(newEntryId, sourceEntry.notes)
        }

        if (sourceEntry.mediaType == MediaType.ANIME) {
            val oldByNumber = db.getEpisodes(sourceEntry.id)
                .filter { it.episodeNumber >= 0.0 }
                .associateBy { it.episodeNumber }
            val fetched = runCatching { extensionManager.fetchEpisodes(targetEntry) }.getOrDefault(emptyList())
            val merged = fetched.map { ep ->
                val old = if (flags.copyProgress && ep.episodeNumber >= 0.0) oldByNumber[ep.episodeNumber] else null
                if (old != null) {
                    ep.copy(
                        animeId = newEntryId,
                        seen = old.seen,
                        bookmark = old.bookmark,
                        fillermark = old.fillermark,
                        lastSecondSeen = old.lastSecondSeen,
                        totalSeconds = maxOf(ep.totalSeconds, old.totalSeconds),
                    )
                } else {
                    ep.copy(animeId = newEntryId)
                }
            }
            if (merged.isNotEmpty()) {
                db.upsertEpisodes(newEntryId, merged, notify = false)
            }
        } else {
            val oldByNumber = db.getChapters(sourceEntry.id)
                .filter { it.chapterNumber >= 0.0 }
                .associateBy { it.chapterNumber }
            val fetched = runCatching { extensionManager.fetchChapters(targetEntry) }.getOrDefault(emptyList())
            val merged = fetched.map { ch ->
                val old = if (flags.copyProgress && ch.chapterNumber >= 0.0) oldByNumber[ch.chapterNumber] else null
                if (old != null) {
                    ch.copy(
                        mangaId = newEntryId,
                        read = old.read,
                        bookmark = old.bookmark,
                        lastPageRead = old.lastPageRead,
                    )
                } else {
                    ch.copy(mangaId = newEntryId)
                }
            }
            if (merged.isNotEmpty()) {
                db.upsertChapters(newEntryId, merged, notify = false)
            }
        }

        val oldTracks = db.getTracks(sourceEntry.id)
        oldTracks.forEach { track ->
            db.upsertTrack(track.copy(id = 0L, entryId = newEntryId), notify = false)
            db.deleteTrack(sourceEntry.id, track.trackerId)
        }

        if (flags.removeOriginal) {
            db.setFavorite(sourceEntry.id, false)
        }

        db.triggerRefresh()
        db.getEntryById(newEntryId) ?: targetEntry
    }

    companion object {
        private const val MAX_CONCURRENCY = 3
    }
}
