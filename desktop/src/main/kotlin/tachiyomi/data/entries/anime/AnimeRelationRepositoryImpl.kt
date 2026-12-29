package tachiyomi.data.entries.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.anime.model.AnimeRelationGroup
import tachiyomi.domain.entries.anime.repository.AnimeRelationRepository
import java.util.concurrent.ConcurrentHashMap

class AnimeRelationRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : AnimeRelationRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private data class RelationCache(val groups: List<Pair<String, List<Long>>>, val fetchedAt: Long)

    private val relations = ConcurrentHashMap<Long, RelationCache>()
    private val changes = MutableStateFlow(0L)

    private fun resolveAnimeId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.ANIME) ?: id

    override fun subscribeRelatedAnime(animeId: Long): Flow<List<AnimeRelationGroup>> =
        changes.map {
            val cache = relations[animeId] ?: return@map emptyList()
            cache.groups.map { (name, ids) ->
                AnimeRelationGroup(
                    name = name,
                    anime = ids.mapNotNull { id ->
                        sqlDelight.getAnimeById(resolveAnimeId(id))?.toDomainAnime(extrasStore)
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
