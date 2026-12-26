package eu.kanade.presentation.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class DownloadQueueListEntry(
    val id: String,
    val entryTitle: String,
    val itemName: String,
    val progress: Float,
    val statusText: String,
    val isPaused: Boolean,
)

/**
 * 1:1 desktop port of Android's `DownloadQueueList`.
 */
@Composable
fun DownloadQueueList(
    items: List<DownloadQueueListEntry>,
    onTogglePause: (DownloadQueueListEntry) -> Unit,
    onCancel: (DownloadQueueListEntry) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items, key = { it.id }) { entry ->
            AnimeDownloadQueueItem(
                entryTitle = entry.entryTitle,
                episodeName = entry.itemName,
                progress = entry.progress,
                statusText = entry.statusText,
                isPaused = entry.isPaused,
                onTogglePause = { onTogglePause(entry) },
                onCancel = { onCancel(entry) },
            )
        }
    }
}
