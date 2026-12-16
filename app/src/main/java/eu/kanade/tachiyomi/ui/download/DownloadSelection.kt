package eu.kanade.tachiyomi.ui.download

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import eu.kanade.presentation.components.AppBar
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadSelectionToolbar(
    count: Int,
    busy: Boolean,
    onClear: () -> Unit,
    onSelectAll: (() -> Unit)?,
    onDelete: () -> Unit,
    onCast: (() -> Unit)?,
    onPlayback: ((Boolean) -> Unit)?,
    onFinished: (Boolean) -> Unit,
    anime: Boolean,
    onBookmark: ((Boolean) -> Unit)? = null,
) {
    AppBar(
        title = count.toString(),
        actionModeCounter = count,
        onCancelActionMode = onClear,
        actionModeActions = {
            if (onSelectAll != null) {
                IconButton(onClick = onSelectAll, enabled = !busy) {
                    Icon(Icons.Outlined.SelectAll, stringResource(MR.strings.action_select_all))
                }
            }
            if (onCast != null) {
                IconButton(onClick = onCast, enabled = !busy) {
                    Icon(Icons.Outlined.Cast, stringResource(TLMR.strings.action_cast))
                }
            }
            IconButton(onClick = onDelete, enabled = !busy) {
                Icon(Icons.Outlined.Delete, stringResource(MR.strings.action_delete))
            }
            var expanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { expanded = true }, enabled = !busy) {
                    Icon(Icons.Outlined.MoreVert, stringResource(TLMR.strings.downloads_more_actions))
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    val close = { expanded = false }
                    if (onPlayback != null) {
                        DownloadsFilterOption(stringResource(AYMR.strings.action_play_internally), close) {
                            onPlayback(false)
                        }
                        DownloadsFilterOption(stringResource(AYMR.strings.action_play_externally), close) {
                            onPlayback(true)
                        }
                    }
                    DownloadsFilterOption(
                        stringResource(if (anime) AYMR.strings.action_mark_as_seen else MR.strings.action_mark_as_read),
                        close,
                    ) { onFinished(true) }
                    DownloadsFilterOption(
                        stringResource(
                            if (anime) AYMR.strings.action_mark_as_unseen else MR.strings.action_mark_as_unread,
                        ),
                        close,
                    ) { onFinished(false) }
                    if (onBookmark != null) {
                        DownloadsFilterOption(stringResource(MR.strings.action_bookmark), close) { onBookmark(true) }
                        DownloadsFilterOption(stringResource(MR.strings.action_remove_bookmark), close) {
                            onBookmark(false)
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun DeleteDownloadSelectionDialog(
    title: String,
    summary: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text("$summary\n\n${stringResource(TLMR.strings.downloads_delete_message)}") },
        confirmButton = {
            TextButton(onClick = onDelete) { Text(stringResource(MR.strings.action_delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_cancel)) }
        },
    )
}
