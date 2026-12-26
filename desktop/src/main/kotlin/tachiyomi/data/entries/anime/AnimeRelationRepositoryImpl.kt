package tachiyomi.data.entries.anime

import com.animetail.desktop.data.DesktopDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.anime.model.AnimeRelationGroup
import tachiyomi.domain.entries.anime.repository.AnimeRelationRepository
import java.util.concurrent.ConcurrentHashMap

class AnimeRelationRepositoryImpl(
    private val db: DesktopDatabase,
) : AnimeRelationRepository {

    private data class RelationCache(val groups: List<Pair<String, List<Long>>>, val fetchedAt: Long)

    private val relations = ConcurrentHashMap<Long, RelationCache>()
    private val changes = MutableStateFlow(0L)

    override fun subscribeRelatedAnime(animeId: Long): Flow<List<AnimeRelationGroup>> =
        changes.map {
            val cache = relations[animeId] ?: return@map emptyList()
            val strategies = db.getAnimeStrategies()
            val flags = db.getAnimeViewerFlags()
            cache.groups.map { (name, ids) ->
                AnimeRelationGroup(
                    name = name,
                    anime = ids.mapNotNull { id ->
                        db.getEntryById(id)?.toDomainAnime(strategies[id] ?: 0, flags[id] ?: 0)
                    },
                )
            }
        }

    override suspend fun getLastFetchedAt(animeId: Long): Long? = relations[animeId]?.fetchedAt

    override suspend fun replaceRelations(
        animeId: Long,
        groups: List<Pair<String, List<Long>>>,
        fetchedAt: Long,
    ) {
        relations[animeId] = RelationCache(groups = groups, fetchedAt = fetchedAt)
        changes.value = changes.value + 1L
    }
}
