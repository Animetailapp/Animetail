package tachiyomi.data.source.manga

import androidx.paging.PagingSource
import androidx.paging.PagingState
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga

sealed class MangaSourcePagingSource(
    protected val source: CatalogueSource,
) : PagingSource<Long, SManga>() {

    abstract suspend fun requestNextPage(currentPage: Int): MangasPage

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, SManga> {
        val page = params.key ?: 1L
        return try {
            val mangasPage = requestNextPage(page.toInt())
            LoadResult.Page(
                data = mangasPage.mangas,
                prevKey = null,
                nextKey = if (mangasPage.hasNextPage) page + 1L else null,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Long, SManga>): Long? = 1L
}

class MangaSourcePopularPagingSource(source: CatalogueSource) : MangaSourcePagingSource(source) {
    override suspend fun requestNextPage(currentPage: Int): MangasPage = source.getPopularManga(currentPage)
}

class MangaSourceLatestPagingSource(source: CatalogueSource) : MangaSourcePagingSource(source) {
    override suspend fun requestNextPage(currentPage: Int): MangasPage = source.getLatestUpdates(currentPage)
}

class MangaSourceSearchPagingSource(
    source: CatalogueSource,
    private val query: String,
    private val filters: FilterList,
) : MangaSourcePagingSource(source) {
    override suspend fun requestNextPage(currentPage: Int): MangasPage =
        source.getSearchManga(currentPage, query, filters)
}
