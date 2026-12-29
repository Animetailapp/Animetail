package tachiyomi.data.source.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.model.FilterList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import tachiyomi.domain.source.manga.model.MangaSourceWithCount
import tachiyomi.domain.source.manga.model.Source
import tachiyomi.domain.source.manga.repository.MangaSourceRepository
import tachiyomi.domain.source.manga.repository.SourcePagingSourceType
import tachiyomi.domain.source.manga.service.MangaSourceManager

class MangaSourceRepositoryImpl(
    private val sourceManager: MangaSourceManager,
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
) : MangaSourceRepository {

    constructor(sourceManager: MangaSourceManager, db: DesktopDatabase) : this(sourceManager, db.sqlDelight, db.extrasStore)

    override fun getMangaSources(): Flow<List<Source>> =
        sourceManager.catalogueSources.map { sources ->
            sources.map { src ->
                Source(
                    id = src.id,
                    lang = src.lang,
                    name = src.name,
                    supportsLatest = src.supportsLatest,
                    isStub = false,
                )
            }
        }

    override fun getOnlineMangaSources(): Flow<List<Source>> =
        getMangaSources().map { list -> list.filterNot { it.isStub || it.id == 0L } }

    override fun getMangaSourcesWithFavoriteCount(): Flow<List<Pair<Source, Long>>> =
        combine(getMangaSources(), sqlDelight.changes) { sources, _ ->
            val counts = sqlDelight.getSourceEntryCounts(MediaType.MANGA).associate { it.sourceId to it.count.toLong() }
            sources.map { it to (counts[it.id] ?: 0L) }
        }

    override fun getMangaSourcesWithNonLibraryManga(): Flow<List<MangaSourceWithCount>> =
        combine(getMangaSources(), sqlDelight.changes) { sources, _ ->
            val byId = sources.associateBy { it.id }
            sqlDelight.getNonLibrarySourceCounts(MediaType.MANGA).mapNotNull { row ->
                val src = byId[row.sourceId] ?: Source(
                    id = row.sourceId,
                    lang = "",
                    name = row.sourceId.toString(),
                    supportsLatest = false,
                    isStub = true,
                )
                MangaSourceWithCount(source = src, count = row.count.toLong())
            }
        }

    override fun searchManga(
        sourceId: Long,
        query: String,
        filterList: FilterList,
    ): SourcePagingSourceType {
        val source = runBlocking { sourceManager.getOrStub(sourceId) } as? CatalogueSource
            ?: error("Manga source $sourceId does not support browsing")
        return MangaSourceSearchPagingSource(source, query, filterList)
    }

    override fun getPopularManga(sourceId: Long): SourcePagingSourceType {
        val source = runBlocking { sourceManager.getOrStub(sourceId) } as? CatalogueSource
            ?: error("Manga source $sourceId does not support browsing")
        return MangaSourcePopularPagingSource(source)
    }

    override fun getLatestManga(sourceId: Long): SourcePagingSourceType {
        val source = runBlocking { sourceManager.getOrStub(sourceId) } as? CatalogueSource
            ?: error("Manga source $sourceId does not support browsing")
        return MangaSourceLatestPagingSource(source)
    }
}
