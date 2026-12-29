package tachiyomi.data.history.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.history.anime.model.AnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import java.util.Date

class AnimeHistoryRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : AnimeHistoryRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveAnimeId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.ANIME) ?: id

    override fun getAnimeHistory(query: String): Flow<List<AnimeHistoryWithRelations>> =
        sqlDelight.changes.map {
            val q = query.trim()
            val historyItems = sqlDelight.getHistory(MediaType.ANIME, limit = 500, extrasStore = extrasStore)
                .filter { q.isEmpty() || it.entryTitle.contains(q, ignoreCase = true) || it.itemName.contains(q, ignoreCase = true) }
            val animesById = sqlDelight.getAllAnimeRows().associateBy { it._id }
            val epsByAnime = sqlDelight.getEpisodesByAnimeIds(historyItems.map { it.entryId }.distinct())
            historyItems.map { item ->
                val anime = animesById[item.entryId]
                val ep = epsByAnime[item.entryId]?.firstOrNull { it._id == item.itemId }
                AnimeHistoryMapper.mapAnimeHistoryWithRelations(
                    historyId = item.id,
                    animeId = item.entryId,
                    episodeId = item.itemId,
                    title = item.entryTitle,
                    thumbnailUrl = item.thumbnailUrl,
                    sourceId = item.sourceId,
                    isFavorite = anime?.favorite ?: false,
                    coverLastModified = anime?.cover_last_modified ?: 0L,
                    episodeNumber = ep?.episode_number ?: -1.0,
                    seenAt = Date(item.lastReadAt),
                )
            }
        }

    override suspend fun getLastAnimeHistory(): AnimeHistoryWithRelations? {
        val item = sqlDelight.getHistory(MediaType.ANIME, limit = 1, extrasStore = extrasStore).firstOrNull()
            ?: return null
        val anime = sqlDelight.getAnimeById(item.entryId)
        val ep = sqlDelight.getEpisodeById(item.itemId)
        return AnimeHistoryMapper.mapAnimeHistoryWithRelations(
            historyId = item.id,
            animeId = item.entryId,
            episodeId = item.itemId,
            title = item.entryTitle,
            thumbnailUrl = item.thumbnailUrl,
            sourceId = item.sourceId,
            isFavorite = anime?.favorite ?: false,
            coverLastModified = anime?.cover_last_modified ?: 0L,
            episodeNumber = ep?.episode_number ?: -1.0,
            seenAt = Date(item.lastReadAt),
        )
    }

    override suspend fun resetAnimeHistory(historyId: Long) {
        sqlDelight.resetHistoryById(MediaType.ANIME, historyId)
    }

    override suspend fun getHistoryByAnimeId(animeId: Long): List<AnimeHistory> =
        sqlDelight.getAnimeHistoryByAnimeId(resolveAnimeId(animeId))
            .map { AnimeHistoryMapper.mapAnimeHistory(id = it._id, episodeId = it.episode_id, seenAt = it.last_seen) }

    override suspend fun getHistoryByAnimeIds(animeIds: List<Long>): Map<Long, List<AnimeHistory>> {
        val resolvedByOrig = animeIds.associateWith { resolveAnimeId(it) }
        val grouped = sqlDelight.getAnimeHistoryByAnimeIds(resolvedByOrig.values.distinct())
            .groupBy({ it.anime_id }) {
                AnimeHistoryMapper.mapAnimeHistory(id = it._id, episodeId = it.episode_id, seenAt = it.last_seen)
            }
        return animeIds.associateWith { id -> grouped[resolvedByOrig[id]].orEmpty() }
    }

    override suspend fun resetHistoryByAnimeId(animeId: Long) {
        sqlDelight.resetHistoryByEntryId(MediaType.ANIME, resolveAnimeId(animeId))
    }

    override suspend fun deleteAllAnimeHistory(): Boolean {
        sqlDelight.deleteAllHistory(MediaType.ANIME)
        return true
    }

    override suspend fun upsertAnimeHistory(historyUpdate: AnimeHistoryUpdate) {
        sqlDelight.upsertAnimeHistoryByEpisodeId(historyUpdate.episodeId, historyUpdate.seenAt.time)
    }
}
