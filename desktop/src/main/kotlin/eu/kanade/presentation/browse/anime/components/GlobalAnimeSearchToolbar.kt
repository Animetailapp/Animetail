package eu.kanade.presentation.browse.anime.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.SearchTopAppBar

@Composable
fun GlobalAnimeSearchToolbar(
    query: String,
    progressDone: Int,
    progressTotal: Int,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onBack: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        SearchTopAppBar(
            title = stringRes("action_global_search", "Global search"),
            initialSearchExpanded = true,
            searchQuery = query,
            onSearchQueryChange = onQueryChange,
            onSearchSubmit = onSearchSubmit,
            onCloseSearch = onBack,
            searchPlaceholder = stringRes("action_search_hint", "Search…"),
        )
        if (progressTotal > 0 && progressDone in 1 until progressTotal) {
            LinearProgressIndicator(
                progress = { progressDone.toFloat() / progressTotal.toFloat() },
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
            )
        }
    }
}
