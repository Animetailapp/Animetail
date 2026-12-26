@file:Suppress("PackageDirectoryMismatch")

package androidx.recyclerview.widget

import androidx.compose.foundation.lazy.LazyListState

class WebtoonLayoutManager(val listState: LazyListState) {

    fun firstVisibleItemIndex(): Int = listState.firstVisibleItemIndex

    fun firstVisibleItemScrollOffset(): Int = listState.firstVisibleItemScrollOffset
}
