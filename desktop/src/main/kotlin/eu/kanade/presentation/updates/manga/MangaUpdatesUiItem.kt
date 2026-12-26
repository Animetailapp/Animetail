package eu.kanade.presentation.updates.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.UpdateEntryItem
import com.animetail.desktop.download.DownloadTask
import eu.kanade.presentation.updates.anime.UpdateEntryRow
import eu.kanade.presentation.updates.anime.UpdateRowMeta

/**
 * Desktop counterpart of Android `MangaUpdatesUiItem.kt` delegating to [UpdateEntryRow].
 */
@Composable
fun MangaUpdatesUiItem(
    item: UpdateEntryItem,
    meta: UpdateRowMeta?,
    downloadTask: DownloadTask?,
    selected: Boolean,
    selectionMode: Boolean,
    onToggleSelect: () -> Unit,
    onOpenDetail: () -> Unit,
    onPlayOrRead: () -> Unit,
    onToggleCompleted: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDownloadClick: () -> Unit,
) {
    UpdateEntryRow(
        item = item,
        meta = meta,
        downloadTask = downloadTask,
        selected = selected,
        selectionMode = selectionMode,
        onToggleSelect = onToggleSelect,
        onOpenDetail = onOpenDetail,
        onPlayOrRead = onPlayOrRead,
        onToggleCompleted = onToggleCompleted,
        onToggleBookmark = onToggleBookmark,
        onToggleFiller = {},
        onCast = {},
        onDownloadClick = onDownloadClick,
    )
}
