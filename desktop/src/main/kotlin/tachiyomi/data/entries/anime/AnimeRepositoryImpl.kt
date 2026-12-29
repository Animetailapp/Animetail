package tachiyomi.data.entries.anime

import aniyomi.domain.anime.SeasonAnime
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.animesource.model.AnimeUpdateStrategy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.source.anime.model.DeletableAnime

class AnimeRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : AnimeRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveAnimeId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.ANIME) ?: id

    override suspend fun getAnimeById(id: Long): Anime {
        val row = sqlDelight.getAnimeById(resolveAnimeId(id))
            ?: throw NoSuchElementException("Anime $id not found")
        return row.toDomainAnime(extrasStore)
    }

    override fun getAnimeByIdAsFlow(id: Long): Flow<Anime> =
        sqlDelight.changes.map { getAnimeById(id) }

    override suspend fun getAnimeByUrlAndSourceId(url: String, sourceId: Long): Anime? =
        sqlDelight.getAnimeByUrlAndSource(url, sourceId)?.toDomainAnime(extrasStore)

    override fun getAnimeByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Anime?> =
        sqlDelight.changes.map { getAnimeByUrlAndSourceId(url, sourceId) }

    override suspend fun getAnimeFavorites(): List<Anime> =
        sqlDelight.getFavoriteAnimeRows().map { it.toDomainAnime(extrasStore) }

    override suspend fun getWatchedAnimeNotInLibrary(): List<Anime> =
        sqlDelight.getWatchedAnimeNotInLibrary().map { it.toDomainAnime(extrasStore) }

    override suspend fun getLibraryAnime(): List<LibraryAnime> {
        val favorites = sqlDelight.getFavoriteAnimeRows()
        if (favorites.isEmpty()) return emptyList()
        val ids = favorites.map { it._id }
        val episodesByAnime = sqlDelight.getEpisodesByAnimeIds(ids)
        val catsByAnime = sqlDelight.getCategoryIdsByEntryIds(MediaType.ANIME, ids)
        val historyByAnime = sqlDelight.getAnimeHistoryByAnimeIds(ids).groupBy { it.anime_id }
        return favorites.map { row ->
            val eps = episodesByAnime[row._id].orEmpty()
            val lastSeen = historyByAnime[row._id]?.maxOfOrNull { it.last_seen?.time ?: 0L } ?: 0L
            LibraryAnime(
                anime = row.toDomainAnime(extrasStore),
                category = catsByAnime[row._id]?.firstOrNull() ?: 0L,
                totalCount = eps.size.toLong(),
                seenCount = eps.count { it.seen }.toLong(),
                bookmarkCount = eps.count { it.bookmark }.toLong(),
                fillermarkCount = eps.count { it.fillermark }.toLong(),
                latestUpload = eps.maxOfOrNull { it.date_upload } ?: 0L,
                episodeFetchedAt = eps.maxOfOrNull { it.date_fetch } ?: 0L,
                lastSeen = lastSeen,
            )
        }
    }

    override fun getLibraryAnimeAsFlow(): Flow<List<LibraryAnime>> =
        sqlDelight.changes.map { getLibraryAnime() }

    override fun getAnimeFavoritesBySourceId(sourceId: Long): Flow<List<Anime>> =
        sqlDelight.changes.map {
            sqlDelight.getFavoriteAnimeBySourceId(sourceId).map { it.toDomainAnime(extrasStore) }
        }

    override suspend fun getDuplicateLibraryAnime(id: Long, title: String): List<Anime> =
        sqlDelight.getDuplicateLibraryAnime(resolveAnimeId(id), title).map { it.toDomainAnime(extrasStore) }

    override suspend fun getUpcomingAnime(
        statuses: Set<Long>,
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<Anime>> = sqlDelight.changes.map {
        val favorites = sqlDelight.getFavoriteAnimeRows().filter { it.status in statuses }
        val catsByAnime = sqlDelight.getCategoryIdsByEntryIds(MediaType.ANIME, favorites.map { it._id })
        favorites.filter { row ->
            val cats = catsByAnime[row._id].orEmpty()
            (includedCategories.isEmpty() || cats.any { it in includedCategories }) &&
                cats.none { it in excludedCategories }
        }.map { it.toDomainAnime(extrasStore) }
    }

    override suspend fun resetAnimeViewerFlags(): Boolean {
        sqlDelight.resetAllViewerFlags()
        sqlDelight.triggerRefresh()
        return true
    }

    override suspend fun setAnimeCategories(animeId: Long, categoryIds: List<Long>) {
        sqlDelight.setEntryCategoriesById(MediaType.ANIME, resolveAnimeId(animeId), categoryIds)
    }

    override suspend fun insertAnime(anime: Anime): Long =
        sqlDelight.insertAnimeRow(anime.toDesktopEntry())

    override suspend fun updateAnime(update: AnimeUpdate): Boolean {
        val resolvedId = resolveAnimeId(update.id)
        sqlDelight.getAnimeById(resolvedId) ?: return false
        sqlDelight.updateAnimeRowById(
            animeId = resolvedId,
            source = update.source,
            url = update.url,
            artist = update.artist,
            author = update.author,
            description = update.description,
            genre = update.genre,
            title = update.title,
            status = update.status,
            thumbnailUrl = update.thumbnailUrl,
            favorite = update.favorite,
            lastUpdate = update.lastUpdate,
            nextUpdate = update.nextUpdate,
            initialized = update.initialized,
            viewerFlags = update.viewerFlags,
            episodeFlags = update.episodeFlags,
            coverLastModified = update.coverLastModified,
            dateAdded = update.dateAdded,
            updateStrategy = update.updateStrategy?.let {
                AnimeUpdateStrategy.entries.getOrElse(it.ordinal) { AnimeUpdateStrategy.ALWAYS_UPDATE }
            },
            calculateInterval = update.fetchInterval?.toLong(),
            version = update.version,
            fetchType = update.fetchType,
            parentId = update.parentId?.let { resolveAnimeId(it) },
            seasonFlags = update.seasonFlags,
            seasonNumber = update.seasonNumber,
            seasonSourceOrder = update.seasonSourceOrder,
            backgroundUrl = update.backgroundUrl,
            backgroundLastModified = update.backgroundLastModified,
            notes = update.notes,
            audioLanguage = update.audioLanguage,
            originalLanguage = update.originalLanguage,
            autoDownload = update.autoDownload,
        )
        return true
    }

    override suspend fun updateAllAnime(animeUpdates: List<AnimeUpdate>): Boolean =
        animeUpdates.all { updateAnime(it) }

    override suspend fun getAnimeSeasonsById(parentId: Long): List<SeasonAnime> {
        val children = sqlDelight.getChildrenByParentId(resolveAnimeId(parentId))
        if (children.isEmpty()) return emptyList()
        val ids = children.map { it._id }
        val episodesByAnime = sqlDelight.getEpisodesByAnimeIds(ids)
        val historyByAnime = sqlDelight.getAnimeHistoryByAnimeIds(ids).groupBy { it.anime_id }
        return children.map { row ->
            val eps = episodesByAnime[row._id].orEmpty()
            val lastSeen = historyByAnime[row._id]?.maxOfOrNull { it.last_seen?.time ?: 0L } ?: 0L
            SeasonAnime(
                anime = row.toDomainAnime(extrasStore),
                totalCount = eps.size.toLong(),
                seenCount = eps.count { it.seen }.toLong(),
                bookmarkCount = eps.count { it.bookmark }.toLong(),
                fillermarkCount = eps.count { it.fillermark }.toLong(),
                latestUpload = eps.maxOfOrNull { it.date_upload } ?: 0L,
                fetchedAt = eps.maxOfOrNull { it.date_fetch } ?: 0L,
                lastSeen = lastSeen,
            )
        }
    }

    override fun getAnimeSeasonsByIdAsFlow(parentId: Long): Flow<List<SeasonAnime>> =
        sqlDelight.changes.map { getAnimeSeasonsById(parentId) }

    override suspend fun removeParentIdByIds(animeIds: List<Long>) {
        sqlDelight.removeParentIdByIds(animeIds.map { resolveAnimeId(it) })
    }

    override fun getDeletableParentAnime(): Flow<List<DeletableAnime>> =
        sqlDelight.changes.map {
            sqlDelight.getAllAnimeRows()
                .filter { !it.favorite && it.parent_id == null }
                .map { row ->
                    AnimeMapper.mapDeletableAnime(
                        id = row._id,
                        source = row.source,
                        fetchType = row.fetch_type,
                    )
                }
        }

    override suspend fun getChildrenByParentId(parentId: Long): List<Anime> =
        sqlDelight.getChildrenByParentId(resolveAnimeId(parentId)).map { it.toDomainAnime(extrasStore) }
}
