package androidx.paging

/**
 * Pure-JVM desktop replacement for AndroidX Paging `PagingSource` so Android
 * `domain/` source repositories and interactors compile zero-copy.
 */
abstract class PagingSource<Key : Any, Value : Any> {

    open val jumpingSupported: Boolean = false
    open val keyReuseSupported: Boolean = false

    abstract suspend fun load(params: LoadParams<Key>): LoadResult<Key, Value>

    abstract fun getRefreshKey(state: PagingState<Key, Value>): Key?

    sealed class LoadParams<Key : Any>(
        val key: Key?,
        val loadSize: Int,
        val placeholdersEnabled: Boolean,
    ) {
        class Refresh<Key : Any>(
            key: Key?,
            loadSize: Int,
            placeholdersEnabled: Boolean,
        ) : LoadParams<Key>(key, loadSize, placeholdersEnabled)

        class Append<Key : Any>(
            key: Key,
            loadSize: Int,
            placeholdersEnabled: Boolean,
        ) : LoadParams<Key>(key, loadSize, placeholdersEnabled)

        class Prepend<Key : Any>(
            key: Key,
            loadSize: Int,
            placeholdersEnabled: Boolean,
        ) : LoadParams<Key>(key, loadSize, placeholdersEnabled)
    }

    sealed class LoadResult<Key : Any, Value : Any> {
        data class Page<Key : Any, Value : Any>(
            val data: List<Value>,
            val prevKey: Key? = null,
            val nextKey: Key? = null,
            val itemsBefore: Int = COUNT_UNDEFINED,
            val itemsAfter: Int = COUNT_UNDEFINED,
        ) : LoadResult<Key, Value>()

        data class Error<Key : Any, Value : Any>(
            val throwable: Throwable,
        ) : LoadResult<Key, Value>()

        class Invalid<Key : Any, Value : Any> : LoadResult<Key, Value>()

        companion object {
            const val COUNT_UNDEFINED: Int = Int.MIN_VALUE
        }
    }
}

class PagingState<Key : Any, Value : Any>(
    val pages: List<PagingSource.LoadResult.Page<Key, Value>>,
    val anchorPosition: Int?,
    val leadingPlaceholderCount: Int = 0,
) {
    fun closestItemToPosition(anchorPosition: Int): Value? {
        if (pages.all { it.data.isEmpty() }) return null
        var pos = anchorPosition - leadingPlaceholderCount
        for (page in pages) {
            if (pos < page.data.size) {
                return page.data.getOrNull(pos.coerceAtLeast(0))
            }
            pos -= page.data.size
        }
        return pages.lastOrNull { it.data.isNotEmpty() }?.data?.lastOrNull()
    }
}
