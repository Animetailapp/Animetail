package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import tachiyomi.presentation.core.components.FastScrollLazyVerticalGrid

/**
 * Desktop counterpart of Android `LazyLibraryGrid.kt` backed by `FastScrollLazyVerticalGrid`.
 */
@Composable
fun LazyLibraryGrid(
    columns: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 8.dp, top = 8.dp, end = 14.dp, bottom = 16.dp),
    content: LazyGridScope.() -> Unit,
) {
    val gridCells = if (columns > 0) {
        GridCells.Fixed(columns.coerceIn(1, 10))
    } else {
        GridCells.Adaptive(128.dp)
    }
    val gridState = rememberLazyGridState()
    Box(modifier = modifier.fillMaxSize()) {
        FastScrollLazyVerticalGrid(
            state = gridState,
            columns = gridCells,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
        DesktopVerticalScrollbar(gridState)
    }
}
