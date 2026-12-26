package eu.kanade.presentation.browse.anime.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes

@Composable
fun BrowseSourceFloatingActionButton(
    onOpenFilters: () -> Unit,
) {
    ExtendedFloatingActionButton(
        onClick = onOpenFilters,
        icon = { Icon(Icons.Default.FilterList, contentDescription = null) },
        text = { Text(stringRes("action_filter", "Filter")) },
    )
}
