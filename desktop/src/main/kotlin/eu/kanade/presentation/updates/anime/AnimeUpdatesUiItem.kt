package eu.kanade.presentation.updates.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.UpdateEntryItem
import com.animetail.desktop.download.DownloadTask

/**
 * Desktop counterpart of Android `AnimeUpdatesUiItem.kt` delegating to [UpdateEntryRow].
 */
@Composable
fun AnimeUpdatesUiItem(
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
    onToggleFiller: () -> Unit,
    onCast: () -> Unit,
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
        onToggleFiller = onToggleFiller,
        onCast = onCast,
        onDownloadClick = onDownloadClick,
    )
}
