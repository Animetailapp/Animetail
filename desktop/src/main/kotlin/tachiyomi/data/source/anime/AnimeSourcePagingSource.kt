package tachiyomi.data.source.anime

import androidx.paging.PagingSource
import androidx.paging.PagingState
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.SAnime

sealed class AnimeSourcePagingSource(
    protected val source: AnimeCatalogueSource,
) : PagingSource<Long, SAnime>() {

    abstract suspend fun requestNextPage(currentPage: Int): AnimesPage

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, SAnime> {
        val page = params.key ?: 1L
        return try {
            val animesPage = requestNextPage(page.toInt())
            LoadResult.Page(
                data = animesPage.animes,
                prevKey = null,
                nextKey = if (animesPage.hasNextPage) page + 1L else null,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Long, SAnime>): Long? = 1L
}

class AnimeSourcePopularPagingSource(source: AnimeCatalogueSource) : AnimeSourcePagingSource(source) {
    override suspend fun requestNextPage(currentPage: Int): AnimesPage = source.getPopularAnime(currentPage)
}

class AnimeSourceLatestPagingSource(source: AnimeCatalogueSource) : AnimeSourcePagingSource(source) {
    override suspend fun requestNextPage(currentPage: Int): AnimesPage = source.getLatestUpdates(currentPage)
}

class AnimeSourceSearchPagingSource(
    source: AnimeCatalogueSource,
    private val query: String,
    private val filters: AnimeFilterList,
) : AnimeSourcePagingSource(source) {
    override suspend fun requestNextPage(currentPage: Int): AnimesPage =
        source.getSearchAnime(currentPage, query, filters)
}
