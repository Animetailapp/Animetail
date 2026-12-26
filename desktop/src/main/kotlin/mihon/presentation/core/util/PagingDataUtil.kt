package mihon.presentation.core.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class PagingData<T : Any>(
    val items: List<T> = emptyList(),
)

class LazyPagingItems<T : Any>(
    val items: List<T> = emptyList(),
) {
    val itemCount: Int get() = items.size

    operator fun get(index: Int): T? = items.getOrNull(index)

    fun peek(index: Int): T? = items.getOrNull(index)
}

@Composable
fun <T : Any> StateFlow<Flow<PagingData<T>>>.collectAsLazyPagingItems(): LazyPagingItems<T> {
    val flow by collectAsState()
    val data by flow.collectAsState(initial = PagingData())
    return LazyPagingItems(data.items)
}
