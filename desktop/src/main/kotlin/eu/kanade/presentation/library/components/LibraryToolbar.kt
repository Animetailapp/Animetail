package eu.kanade.presentation.library.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.SearchTopAppBar
import com.animetail.desktop.ui.theme.active

/**
 * Desktop counterpart of Android `LibraryToolbar.kt` supporting search, active filter tint,
 * bulk selection actions, and the 5-tap secret category unlock gesture.
 */
@Composable
fun LibraryToolbar(
    title: String,
    countBadge: Int,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    filtersActive: Boolean,
    selectionMode: Boolean,
    selectedCount: Int,
    onCancelSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onSelectInverse: () -> Unit,
    onOpenFilters: () -> Unit,
    onTitleTap: () -> Unit,
    overflowMenu: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth().clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { if (!selectionMode) onTitleTap() },
        ),
    ) {
        SearchTopAppBar(
            title = title,
            countBadge = countBadge,
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            searchPlaceholder = "${stringRes("action_search", "Search")}…",
            actionModeCount = if (selectionMode) selectedCount else 0,
            onCancelActionMode = onCancelSelection,
            actionModeActions = {
                IconButton(onClick = onSelectAll) {
                    Icon(
                        Icons.Default.SelectAll,
                        contentDescription = stringRes("action_select_all", "Select all"),
                    )
                }
                IconButton(onClick = onSelectInverse) {
                    Icon(
                        Icons.Default.FlipToFront,
                        contentDescription = stringRes("action_select_inverse", "Select inverse"),
                    )
                }
            },
            actions = {
                IconButton(onClick = onOpenFilters) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = stringRes("action_filter", "Filter"),
                        tint = if (filtersActive) {
                            MaterialTheme.colorScheme.active
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
                overflowMenu()
            },
        )
    }
}
