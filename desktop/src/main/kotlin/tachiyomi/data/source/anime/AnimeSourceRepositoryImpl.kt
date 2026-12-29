package tachiyomi.data.source.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.domain.source.anime.model.StubAnimeSource
import tachiyomi.domain.source.anime.repository.AnimeSourcePagingSourceType
import tachiyomi.domain.source.anime.repository.AnimeSourceRepository
import tachiyomi.domain.source.anime.service.AnimeSourceManager

class AnimeSourceRepositoryImpl(
    private val sourceManager: AnimeSourceManager,
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
) : AnimeSourceRepository {

    constructor(sourceManager: AnimeSourceManager, db: DesktopDatabase) : this(sourceManager, db.sqlDelight, db.extrasStore)

    override fun getAnimeSources(): Flow<List<AnimeSource>> =
        sourceManager.sources.map { sources ->
            sources.map { src ->
                AnimeSource(
                    id = src.id,
                    lang = src.lang,
                    name = src.name,
                    supportsLatest = (src as? AnimeCatalogueSource)?.supportsLatest ?: false,
                    isStub = src is StubAnimeSource,
                )
            }
        }

    override fun getOnlineAnimeSources(): Flow<List<AnimeSource>> =
        getAnimeSources().map { list -> list.filterNot { it.isStub || it.id == 0L } }

    override fun getAnimeSourcesWithFavoriteCount(): Flow<List<Pair<AnimeSource, Long>>> =
        combine(getAnimeSources(), sqlDelight.changes) { sources, _ ->
            val counts = sqlDelight.getSourceEntryCounts(MediaType.ANIME).associate { it.sourceId to it.count.toLong() }
            sources.map { it to (counts[it.id] ?: 0L) }
        }

    override fun searchAnime(
        sourceId: Long,
        query: String,
        filterList: AnimeFilterList,
    ): AnimeSourcePagingSourceType {
        val source = sourceManager.getOrStub(sourceId) as? AnimeCatalogueSource
            ?: error("Anime source $sourceId does not support browsing")
        return AnimeSourceSearchPagingSource(source, query, filterList)
    }

    override fun getPopularAnime(sourceId: Long): AnimeSourcePagingSourceType {
        val source = sourceManager.getOrStub(sourceId) as? AnimeCatalogueSource
            ?: error("Anime source $sourceId does not support browsing")
        return AnimeSourcePopularPagingSource(source)
    }

    override fun getLatestAnime(sourceId: Long): AnimeSourcePagingSourceType {
        val source = sourceManager.getOrStub(sourceId) as? AnimeCatalogueSource
            ?: error("Anime source $sourceId does not support browsing")
        return AnimeSourceLatestPagingSource(source)
    }
}
