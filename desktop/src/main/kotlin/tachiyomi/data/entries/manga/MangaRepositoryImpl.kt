package tachiyomi.data.entries.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.MangaRemoteUpdate
import tachiyomi.domain.entries.manga.model.MangaUpdate
import tachiyomi.domain.entries.manga.repository.MangaRepository
import tachiyomi.domain.library.manga.LibraryManga

class MangaRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : MangaRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveMangaId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.MANGA) ?: id

    override suspend fun getMangaById(id: Long): Manga {
        val row = sqlDelight.getMangaById(resolveMangaId(id))
            ?: throw NoSuchElementException("Manga $id not found")
        return row.toDomainManga(extrasStore)
    }

    override fun getMangaByIdAsFlow(id: Long): Flow<Manga> =
        sqlDelight.changes.map { getMangaById(id) }

    override suspend fun getMangaByUrlAndSourceId(url: String, sourceId: Long): Manga? =
        sqlDelight.getMangaByUrlAndSource(url, sourceId)?.toDomainManga(extrasStore)

    override fun getMangaByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Manga?> =
        sqlDelight.changes.map { getMangaByUrlAndSourceId(url, sourceId) }

    override suspend fun getMangaFavorites(): List<Manga> =
        sqlDelight.getFavoriteMangaRows().map { it.toDomainManga(extrasStore) }

    override suspend fun getReadMangaNotInLibrary(): List<Manga> =
        sqlDelight.getReadMangaNotInLibrary().map { it.toDomainManga(extrasStore) }

    override suspend fun getLibraryManga(): List<LibraryManga> {
        val favorites = sqlDelight.getFavoriteMangaRows()
        if (favorites.isEmpty()) return emptyList()
        val ids = favorites.map { it.id }
        val chaptersByManga = sqlDelight.getChaptersByMangaIds(ids)
        val catsByManga = sqlDelight.getCategoryIdsByEntryIds(MediaType.MANGA, ids)
        val historyByManga = sqlDelight.getMangaHistoryByMangaIds(ids).groupBy { it.manga_id }
        return favorites.map { row ->
            val chapters = chaptersByManga[row.id].orEmpty()
            val extras = extrasStore?.getEntryExtras(MediaType.MANGA, row.source_id, row.remote_url)
            val lastRead = historyByManga[row.id]?.maxOfOrNull { it.read_at?.time ?: 0L } ?: 0L
            MangaMapper.mapLibraryManga(
                id = row.id,
                sourceId = row.source_id,
                remoteUrl = row.remote_url,
                remoteTitle = extras?.customTitle?.takeIf { it.isNotBlank() } ?: row.remote_title,
                remoteAuthor = extras?.customAuthor?.takeIf { it.isNotBlank() } ?: row.remote_author,
                remoteArtist = extras?.customArtist?.takeIf { it.isNotBlank() } ?: row.remote_artist,
                remoteDescription = extras?.customDescription?.takeIf { it.isNotBlank() } ?: row.remote_description,
                remoteGenre = extras?.customGenres ?: row.remote_genre.orEmpty(),
                remoteStatus = row.remote_status,
                remoteCover = row.remote_cover,
                remoteUpdateStrategy = row.remote_update_strategy,
                remoteMemo = row.remote_memo,
                userFavoriteAt = row.user_favorite_at ?: 0L,
                userNotes = row.user_notes,
                userReaderFlags = row.user_reader_flags,
                userChapterFlags = row.user_chapter_flags,
                stateChapterLastUpdate = maxOf(row.state_chapter_last_update ?: 0L, extras?.lastUpdatedAt ?: 0L),
                stateChapterNextUpdate = row.state_chapter_next_update ?: 0L,
                stateChapterFetchInterval = row.state_chapter_fetch_interval,
                stateCoverLastModified = row.state_cover_last_modified,
                stateInitialized = row.state_initialized,
                totalCount = chapters.size.toLong(),
                readCount = chapters.count { it.user_read }.toDouble(),
                latestUpload = chapters.maxOfOrNull { it.remote_date_upload } ?: 0L,
                chapterFetchedAt = chapters.maxOfOrNull { it.state_date_fetch } ?: 0L,
                lastRead = lastRead,
                bookmarkCount = chapters.count { it.user_bookmark }.toDouble(),
                category = catsByManga[row.id]?.firstOrNull() ?: 0L,
            )
        }
    }

    override fun getLibraryMangaAsFlow(): Flow<List<LibraryManga>> =
        sqlDelight.changes.map { getLibraryManga() }

    override fun getMangaFavoritesBySourceId(sourceId: Long): Flow<List<Manga>> =
        sqlDelight.changes.map {
            sqlDelight.getFavoriteMangaBySourceId(sourceId).map { it.toDomainManga(extrasStore) }
        }

    override suspend fun getDuplicateLibraryManga(id: Long, title: String): List<Manga> =
        sqlDelight.getDuplicateLibraryManga(resolveMangaId(id), title).map { it.toDomainManga(extrasStore) }

    override suspend fun getUpcomingManga(
        statuses: Set<Long>,
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<Manga>> = sqlDelight.changes.map {
        val favorites = sqlDelight.getFavoriteMangaRows().filter { it.remote_status in statuses }
        val catsByManga = sqlDelight.getCategoryIdsByEntryIds(MediaType.MANGA, favorites.map { it.id })
        favorites.filter { row ->
            val cats = catsByManga[row.id].orEmpty()
            (includedCategories.isEmpty() || cats.any { it in includedCategories }) &&
                cats.none { it in excludedCategories }
        }.map { it.toDomainManga(extrasStore) }
    }

    override suspend fun resetMangaViewerFlags(): Boolean {
        sqlDelight.resetAllViewerFlags()
        sqlDelight.triggerRefresh()
        return true
    }

    override suspend fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean) {
        sqlDelight.deleteNonLibraryManga(sourceIds, keepReadManga)
    }

    override suspend fun setMangaCategories(mangaId: Long, categoryIds: List<Long>) {
        sqlDelight.setEntryCategoriesById(MediaType.MANGA, resolveMangaId(mangaId), categoryIds)
    }

    override suspend fun insertManga(manga: Manga): Long =
        sqlDelight.insertMangaRow(manga.toDesktopEntry())

    override suspend fun getExcludedScanlators(mangaId: Long): Set<String> =
        sqlDelight.getExcludedScanlators(resolveMangaId(mangaId))

    override suspend fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>> {
        val resolvedByOrig = mangaIds.associateWith { resolveMangaId(it) }
        val byResolved = sqlDelight.getExcludedScanlatorsByMangaIds(resolvedByOrig.values.distinct())
        return mangaIds.associateWith { id -> byResolved[resolvedByOrig[id]].orEmpty() }
    }

    override fun getExcludedScanlatorsAsFlow(mangaId: Long): Flow<Set<String>> =
        sqlDelight.changes.map { getExcludedScanlators(mangaId) }

    override suspend fun setExcludedScanlators(mangaId: Long, excludedScanlators: Set<String>) {
        sqlDelight.setExcludedScanlators(resolveMangaId(mangaId), excludedScanlators)
    }

    override suspend fun updateManga(update: MangaUpdate): Boolean {
        val resolvedId = resolveMangaId(update.id)
        sqlDelight.getMangaById(resolvedId) ?: return false
        sqlDelight.updateMangaRowById(
            mangaId = resolvedId,
            userFavoriteAtSet = update.favoriteAt != null,
            userFavoriteAt = update.favoriteAt,
            userNotes = update.notes,
            userReaderFlags = update.viewerFlags,
            userChapterFlags = update.chapterFlags,
            stateChapterLastUpdate = update.lastUpdate,
            stateChapterNextUpdate = update.nextUpdate,
            stateChapterFetchInterval = update.fetchInterval?.toLong(),
            stateCoverLastModified = update.coverLastModified,
        )
        return true
    }

    override suspend fun updateMangaRemote(update: MangaRemoteUpdate): Boolean {
        val resolvedId = resolveMangaId(update.id)
        sqlDelight.getMangaById(resolvedId) ?: return false
        sqlDelight.updateMangaRemoteRowById(
            mangaId = resolvedId,
            remoteTitle = update.title,
            remoteAuthor = update.author,
            remoteArtist = update.artist,
            remoteDescription = update.description,
            remoteGenre = update.genre,
            remoteStatus = update.status,
            remoteCover = update.thumbnailUrl,
            remoteUpdateStrategy = update.updateStrategy,
            remoteMemo = update.memo,
            stateCoverLastModified = update.coverLastModified,
            stateInitialized = update.initialized,
        )
        return true
    }

    override suspend fun updateAllManga(mangaUpdates: List<MangaUpdate>): Boolean =
        mangaUpdates.all { updateManga(it) }
}
