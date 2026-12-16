package eu.kanade.presentation.download.library.catalog

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.SearchToolbar
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedTitlesSearchBar(
    query: String?,
    onQueryChange: (String?) -> Unit,
    queued: Int,
    overArtwork: Boolean,
    modifier: Modifier,
    onNavigateUp: () -> Unit,
    onOpenQueue: () -> Unit,
    menu: @Composable () -> Unit,
) {
    SearchToolbar(
        searchQuery = query,
        modifier = modifier,
        backgroundColor = if (overArtwork) Color.Transparent else null,
        expandedHeight = if (overArtwork) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
        onChangeSearchQuery = onQueryChange,
        titleContent = { Text(stringResource(TLMR.strings.downloads_library_title)) },
        navigateUp = onNavigateUp,
        actions = {
            val queueLabel = stringResource(MR.strings.label_download_queue)
            val description = if (queued > 0) {
                stringResource(TLMR.strings.downloads_queue_count, queueLabel, queued)
            } else {
                queueLabel
            }
            IconButton(
                onClick = onOpenQueue,
                modifier = Modifier.semantics { contentDescription = description },
            ) {
                BadgedBox(badge = {
                    if (queued > 0) Badge { Text(if (queued > 99) "99+" else queued.toString()) }
                }) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                }
            }
            menu()
        },
    )
}
