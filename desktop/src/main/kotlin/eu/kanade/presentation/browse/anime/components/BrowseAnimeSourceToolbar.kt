package eu.kanade.presentation.browse.anime.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.SearchTopAppBar

@Composable
fun BrowseAnimeSourceToolbar(
    title: String,
    searchQuery: String,
    searchPlaceholder: String? = null,
    initialSearchExpanded: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    SearchTopAppBar(
        title = title,
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringRes("action_webview_back", "Back"),
                )
            }
        },
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        onSearchSubmit = onSearchSubmit,
        initialSearchExpanded = initialSearchExpanded,
        searchPlaceholder = searchPlaceholder ?: stringRes("action_search_hint", "Search…"),
        actions = actions,
    )
}
