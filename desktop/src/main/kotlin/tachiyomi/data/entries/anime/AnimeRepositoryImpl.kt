package tachiyomi.data.entries.anime

import aniyomi.domain.anime.SeasonAnime
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.source.anime.model.DeletableAnime

class AnimeRepositoryImpl(
    private val db: DesktopDatabase,
) : AnimeRepository {

    override suspend fun getAnimeById(id: Long): Anime {
        val entry = db.getEntryById(id) ?: throw NoSuchElementException("Anime $id not found")
        return entry.toDomainAnime(
            db.getAnimeStrategies()[id] ?: 0,
            db.getAnimeViewerFlags()[id] ?: 0,
        )
    }

    override fun getAnimeByIdAsFlow(id: Long): Flow<Anime> =
        db.changes.map { getAnimeById(id) }

    override suspend fun getAnimeByUrlAndSourceId(url: String, sourceId: Long): Anime? =
        db.getEntryByKey(MediaType.ANIME, sourceId, url)?.let { entry ->
            entry.toDomainAnime(
                db.getAnimeStrategies()[entry.id] ?: 0,
                db.getAnimeViewerFlags()[entry.id] ?: 0,
            )
        }

    override fun getAnimeByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Anime?> =
        db.changes.map { getAnimeByUrlAndSourceId(url, sourceId) }

    override suspend fun getAnimeFavorites(): List<Anime> {
        val strategies = db.getAnimeStrategies()
        val flags = db.getAnimeViewerFlags()
        return db.getLibraryEntries(MediaType.ANIME).map {
            it.toDomainAnime(strategies[it.id] ?: 0, flags[it.id] ?: 0)
        }
    }

    override suspend fun getWatchedAnimeNotInLibrary(): List<Anime> {
        val strategies = db.getAnimeStrategies()
        val flags = db.getAnimeViewerFlags()
        return db.getAllEntries(MediaType.ANIME)
            .filter { !it.favorite && db.getEpisodes(it.id).any { ep -> ep.seen } }
            .map { it.toDomainAnime(strategies[it.id] ?: 0, flags[it.id] ?: 0) }
    }

    override suspend fun getLibraryAnime(): List<LibraryAnime> {
        val strategies = db.getAnimeStrategies()
        val flags = db.getAnimeViewerFlags()
        return db.getLibraryEntries(MediaType.ANIME).map { entry ->
            val eps = db.getEpisodes(entry.id)
            LibraryAnime(
                anime = entry.toDomainAnime(strategies[entry.id] ?: 0, flags[entry.id] ?: 0),
                category = entry.categoryIds.firstOrNull() ?: 0L,
                totalCount = eps.size.toLong(),
                seenCount = eps.count { it.seen }.toLong(),
                bookmarkCount = eps.count { it.bookmark }.toLong(),
                fillermarkCount = eps.count { it.fillermark }.toLong(),
                latestUpload = eps.maxOfOrNull { it.dateUpload } ?: 0L,
                episodeFetchedAt = eps.maxOfOrNull { it.dateFetch } ?: 0L,
                lastSeen = entry.lastReadAt,
            )
        }
    }

    override fun getLibraryAnimeAsFlow(): Flow<List<LibraryAnime>> =
        db.changes.map { getLibraryAnime() }

    override fun getAnimeFavoritesBySourceId(sourceId: Long): Flow<List<Anime>> =
        db.changes.map { getAnimeFavorites().filter { it.source == sourceId } }

    override suspend fun getDuplicateLibraryAnime(id: Long, title: String): List<Anime> {
        val strategies = db.getAnimeStrategies()
        val flags = db.getAnimeViewerFlags()
        return db.findLibraryDuplicates(MediaType.ANIME, title, id).map {
            it.toDomainAnime(strategies[it.id] ?: 0, flags[it.id] ?: 0)
        }
    }

    override suspend fun getUpcomingAnime(
        statuses: Set<Long>,
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<Anime>> = db.changes.map {
        val strategies = db.getAnimeStrategies()
        val flags = db.getAnimeViewerFlags()
        db.getLibraryEntries(MediaType.ANIME)
            .filter { it.status.toLong() in statuses }
            .filter { entry ->
                val cats = entry.categoryIds
                (includedCategories.isEmpty() || cats.any { it in includedCategories }) &&
                    cats.none { it in excludedCategories }
            }
            .map { it.toDomainAnime(strategies[it.id] ?: 0, flags[it.id] ?: 0) }
    }

    override suspend fun resetAnimeViewerFlags(): Boolean {
        db.resetAllViewerFlags()
        return true
    }

    override suspend fun setAnimeCategories(animeId: Long, categoryIds: List<Long>) {
        db.setEntryCategories(animeId, categoryIds)
    }

    override suspend fun insertAnime(anime: Anime): Long =
        db.upsertEntry(anime.toDesktopEntry())

    override suspend fun updateAnime(update: AnimeUpdate): Boolean {
        val current = db.getEntryById(update.id) ?: return false
        db.upsertEntry(
            current.copy(
                sourceId = update.source ?: current.sourceId,
                favorite = update.favorite ?: current.favorite,
                lastUpdatedAt = update.lastUpdate ?: current.lastUpdatedAt,
                dateAdded = update.dateAdded ?: current.dateAdded,
                url = update.url ?: current.url,
                title = update.title ?: current.title,
                artist = update.artist ?: current.artist,
                author = update.author ?: current.author,
                description = update.description ?: current.description,
                genres = update.genre ?: current.genres,
                status = update.status?.toInt() ?: current.status,
                thumbnailUrl = update.thumbnailUrl ?: current.thumbnailUrl,
                backgroundUrl = update.backgroundUrl ?: current.backgroundUrl,
                initialized = update.initialized ?: current.initialized,
                notes = update.notes ?: current.notes,
                parentId = update.parentId ?: current.parentId,
                seasonNumber = update.seasonNumber ?: current.seasonNumber,
                audioLanguage = update.audioLanguage ?: current.audioLanguage,
            ),
        )
        update.updateStrategy?.let { db.updateEntryUpdateStrategy(update.id, it.ordinal) }
        update.viewerFlags?.let { db.updateEntryViewerFlags(update.id, it.toInt()) }
        return true
    }

    override suspend fun updateAllAnime(animeUpdates: List<AnimeUpdate>): Boolean =
        animeUpdates.all { updateAnime(it) }

    override suspend fun getAnimeSeasonsById(parentId: Long): List<SeasonAnime> {
        val strategies = db.getAnimeStrategies()
        val flags = db.getAnimeViewerFlags()
        return db.getSeasons(parentId).map { entry ->
            val eps = db.getEpisodes(entry.id)
            SeasonAnime(
                anime = entry.toDomainAnime(strategies[entry.id] ?: 0, flags[entry.id] ?: 0),
                totalCount = eps.size.toLong(),
                seenCount = eps.count { it.seen }.toLong(),
                bookmarkCount = eps.count { it.bookmark }.toLong(),
                fillermarkCount = eps.count { it.fillermark }.toLong(),
                latestUpload = eps.maxOfOrNull { it.dateUpload } ?: 0L,
                fetchedAt = eps.maxOfOrNull { it.dateFetch } ?: 0L,
                lastSeen = entry.lastReadAt,
            )
        }
    }

    override fun getAnimeSeasonsByIdAsFlow(parentId: Long): Flow<List<SeasonAnime>> =
        db.changes.map { getAnimeSeasonsById(parentId) }

    override suspend fun removeParentIdByIds(animeIds: List<Long>) {
        animeIds.forEach { db.updateEntryParentId(it, null) }
    }

    override fun getDeletableParentAnime(): Flow<List<DeletableAnime>> =
        db.changes.map {
            db.getAllEntries(MediaType.ANIME)
                .filter { !it.favorite && it.parentId == null }
                .map { entry ->
                    AnimeMapper.mapDeletableAnime(
                        id = entry.id,
                        source = entry.sourceId,
                        fetchType = runCatching {
                            eu.kanade.tachiyomi.animesource.model.FetchType.valueOf(entry.fetchType)
                        }.getOrDefault(eu.kanade.tachiyomi.animesource.model.FetchType.Episodes),
                    )
                }
        }

    override suspend fun getChildrenByParentId(parentId: Long): List<Anime> {
        val strategies = db.getAnimeStrategies()
        val flags = db.getAnimeViewerFlags()
        return db.getSeasons(parentId).map {
            it.toDomainAnime(strategies[it.id] ?: 0, flags[it.id] ?: 0)
        }
    }
}
