package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreEntry
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.screens.EmptyScreen

@Composable
fun ExtensionStoresContent(
    stores: List<ExtensionStoreEntry>,
    paddingValues: PaddingValues,
    onOpenWebsite: (ExtensionStoreEntry) -> Unit,
    onDeleteClick: (ExtensionStoreEntry) -> Unit,
) {
    if (stores.isEmpty()) {
        EmptyScreen(
            message = stringRes("extensionStoresScreen.emptyLabel", "You haven't added an extension store yet"),
            modifier = Modifier.padding(paddingValues),
        )
        return
    }
    ScrollbarLazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = paddingValues.calculateTopPadding() + 8.dp,
            bottom = paddingValues.calculateBottomPadding() + 80.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(stores, key = { it.baseUrl }) { store ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = store.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = store.baseUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onOpenWebsite(store) }) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInBrowser,
                            contentDescription = stringRes("action_open_in_browser", "Open in browser"),
                        )
                    }
                    IconButton(onClick = { onDeleteClick(store) }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringRes("action_delete", "Delete"),
                        )
                    }
                }
            }
        }
    }
}
