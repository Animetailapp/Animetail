package tachiyomi.data.entries.manga

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.MangaRemoteUpdate
import tachiyomi.domain.entries.manga.model.MangaUpdate
import tachiyomi.domain.entries.manga.repository.MangaRepository
import tachiyomi.domain.library.manga.LibraryManga
import java.util.concurrent.ConcurrentHashMap

class MangaRepositoryImpl(
    private val db: DesktopDatabase,
) : MangaRepository {

    private val excludedScanlators = ConcurrentHashMap<Long, Set<String>>()
    private val scanlatorChanges = MutableStateFlow(0L)

    override suspend fun getMangaById(id: Long): Manga {
        val entry = db.getEntryById(id) ?: throw NoSuchElementException("Manga $id not found")
        return entry.toDomainManga(
            db.getEntryUpdateStrategies()[id] ?: 0,
            db.getEntryViewerFlags()[id] ?: 0,
        )
    }

    override fun getMangaByIdAsFlow(id: Long): Flow<Manga> =
        db.changes.map { getMangaById(id) }

    override suspend fun getMangaByUrlAndSourceId(url: String, sourceId: Long): Manga? =
        db.getEntryByKey(MediaType.MANGA, sourceId, url)?.let { entry ->
            entry.toDomainManga(
                db.getEntryUpdateStrategies()[entry.id] ?: 0,
                db.getEntryViewerFlags()[entry.id] ?: 0,
            )
        }

    override fun getMangaByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Manga?> =
        db.changes.map { getMangaByUrlAndSourceId(url, sourceId) }

    override suspend fun getMangaFavorites(): List<Manga> {
        val strategies = db.getEntryUpdateStrategies()
        val flags = db.getEntryViewerFlags()
        return db.getLibraryEntries(MediaType.MANGA).map {
            it.toDomainManga(strategies[it.id] ?: 0, flags[it.id] ?: 0)
        }
    }

    override suspend fun getReadMangaNotInLibrary(): List<Manga> {
        val strategies = db.getEntryUpdateStrategies()
        val flags = db.getEntryViewerFlags()
        return db.getAllEntries(MediaType.MANGA)
            .filter { !it.favorite && db.getChapters(it.id).any { ch -> ch.read } }
            .map { it.toDomainManga(strategies[it.id] ?: 0, flags[it.id] ?: 0) }
    }

    override suspend fun getLibraryManga(): List<LibraryManga> {
        val strategies = db.getEntryUpdateStrategies()
        val flags = db.getEntryViewerFlags()
        return db.getLibraryEntries(MediaType.MANGA).map { entry ->
            val chapters = db.getChapters(entry.id)
            MangaMapper.mapLibraryManga(
                id = entry.id,
                sourceId = entry.sourceId,
                remoteUrl = entry.url,
                remoteTitle = entry.effectiveTitle,
                remoteAuthor = entry.effectiveAuthor,
                remoteArtist = entry.effectiveArtist,
                remoteDescription = entry.effectiveDescription,
                remoteGenre = entry.effectiveGenres,
                remoteStatus = entry.status.toLong(),
                remoteCover = entry.thumbnailUrl,
                remoteUpdateStrategy = eu.kanade.tachiyomi.source.model.UpdateStrategy.entries
                    .getOrElse(strategies[entry.id] ?: 0) { eu.kanade.tachiyomi.source.model.UpdateStrategy.ALWAYS_UPDATE },
                remoteMemo = kotlinx.serialization.json.JsonObject(emptyMap()),
                userFavoriteAt = entry.dateAdded,
                userNotes = entry.notes,
                userReaderFlags = (flags[entry.id] ?: 0).toLong(),
                userChapterFlags = 0L,
                stateChapterLastUpdate = entry.lastUpdatedAt,
                stateChapterNextUpdate = 0L,
                stateChapterFetchInterval = 0L,
                stateCoverLastModified = entry.lastModifiedAt,
                stateInitialized = entry.initialized,
                totalCount = chapters.size.toLong(),
                readCount = chapters.count { it.read }.toDouble(),
                latestUpload = chapters.maxOfOrNull { it.dateUpload } ?: 0L,
                chapterFetchedAt = chapters.maxOfOrNull { it.dateFetch } ?: 0L,
                lastRead = entry.lastReadAt,
                bookmarkCount = chapters.count { it.bookmark }.toDouble(),
                category = entry.categoryIds.firstOrNull() ?: 0L,
            )
        }
    }

    override fun getLibraryMangaAsFlow(): Flow<List<LibraryManga>> =
        db.changes.map { getLibraryManga() }

    override fun getMangaFavoritesBySourceId(sourceId: Long): Flow<List<Manga>> =
        db.changes.map { getMangaFavorites().filter { it.source == sourceId } }

    override suspend fun getDuplicateLibraryManga(id: Long, title: String): List<Manga> {
        val strategies = db.getEntryUpdateStrategies()
        val flags = db.getEntryViewerFlags()
        return db.findLibraryDuplicates(MediaType.MANGA, title, id).map {
            it.toDomainManga(strategies[it.id] ?: 0, flags[it.id] ?: 0)
        }
    }

    override suspend fun getUpcomingManga(
        statuses: Set<Long>,
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<Manga>> = db.changes.map {
        val strategies = db.getEntryUpdateStrategies()
        val flags = db.getEntryViewerFlags()
        db.getLibraryEntries(MediaType.MANGA)
            .filter { it.status.toLong() in statuses }
            .filter { entry ->
                val cats = entry.categoryIds
                (includedCategories.isEmpty() || cats.any { it in includedCategories }) &&
                    cats.none { it in excludedCategories }
            }
            .map { it.toDomainManga(strategies[it.id] ?: 0, flags[it.id] ?: 0) }
    }

    override suspend fun resetMangaViewerFlags(): Boolean {
        db.resetAllViewerFlags()
        return true
    }

    override suspend fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean) {
        db.deleteNonLibraryEntries(MediaType.MANGA, sourceIds)
    }

    override suspend fun setMangaCategories(mangaId: Long, categoryIds: List<Long>) {
        db.setEntryCategories(mangaId, categoryIds)
    }

    override suspend fun insertManga(manga: Manga): Long =
        db.upsertEntry(manga.toDesktopEntry())

    override suspend fun getExcludedScanlators(mangaId: Long): Set<String> =
        excludedScanlators[mangaId].orEmpty()

    override suspend fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>> =
        mangaIds.associateWith { excludedScanlators[it].orEmpty().toList() }

    override fun getExcludedScanlatorsAsFlow(mangaId: Long): Flow<Set<String>> =
        scanlatorChanges.map { excludedScanlators[mangaId].orEmpty() }

    override suspend fun setExcludedScanlators(mangaId: Long, excludedScanlators: Set<String>) {
        this.excludedScanlators[mangaId] = excludedScanlators
        scanlatorChanges.value = scanlatorChanges.value + 1L
    }

    override suspend fun updateManga(update: MangaUpdate): Boolean {
        val current = db.getEntryById(update.id) ?: return false
        db.upsertEntry(
            current.copy(
                favorite = if (update.favoriteAt != null) true else current.favorite,
                lastUpdatedAt = update.lastUpdate ?: current.lastUpdatedAt,
                dateAdded = update.favoriteAt ?: current.dateAdded,
                lastModifiedAt = update.coverLastModified ?: current.lastModifiedAt,
                notes = update.notes ?: current.notes,
            ),
        )
        update.viewerFlags?.let { db.updateEntryViewerFlags(update.id, it.toInt()) }
        return true
    }

    override suspend fun updateMangaRemote(update: MangaRemoteUpdate): Boolean {
        val current = db.getEntryById(update.id) ?: return false
        db.upsertEntry(
            current.copy(
                title = update.title ?: current.title,
                artist = update.artist ?: current.artist,
                author = update.author ?: current.author,
                description = update.description ?: current.description,
                genres = update.genre ?: current.genres,
                status = update.status.toInt(),
                thumbnailUrl = update.thumbnailUrl ?: current.thumbnailUrl,
                initialized = update.initialized,
                lastModifiedAt = update.coverLastModified ?: current.lastModifiedAt,
            ),
        )
        db.updateEntryUpdateStrategy(update.id, update.updateStrategy.ordinal)
        return true
    }

    override suspend fun updateAllManga(mangaUpdates: List<MangaUpdate>): Boolean =
        mangaUpdates.all { updateManga(it) }
}
