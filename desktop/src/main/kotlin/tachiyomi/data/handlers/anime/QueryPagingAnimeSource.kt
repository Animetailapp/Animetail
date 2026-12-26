package tachiyomi.data.handlers.anime

import androidx.paging.PagingSource
import androidx.paging.PagingState

class QueryPagingAnimeSource<RowType : Any>(
    private val provider: (limit: Long, offset: Long) -> List<RowType>,
) : PagingSource<Long, RowType>() {

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, RowType> {
        return try {
            val offset = params.key ?: 0L
            val limit = params.loadSize.toLong()
            val data = provider(limit, offset)
            LoadResult.Page(
                data = data,
                prevKey = if (offset <= 0L) null else (offset - limit).coerceAtLeast(0L),
                nextKey = if (data.size < params.loadSize) null else offset + data.size,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Long, RowType>): Long? = 0L
}
