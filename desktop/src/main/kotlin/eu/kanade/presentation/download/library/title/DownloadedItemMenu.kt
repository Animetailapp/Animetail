package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check

@Composable
fun DownloadedItemMenu(
    anime: Boolean,
    item: DownloadedItem,
    onDetails: () -> Unit,
    compactArtwork: Boolean,
    enabled: Boolean,
    onOpen: () -> Unit,
    onAlternatePlayer: (Boolean) -> Unit,
    onCast: (() -> Unit)?,
    onToggleFinished: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val progressLabel = if (item.finished) {
        stringRes("action_mark_as_unread", "Mark unfinished")
    } else {
        stringRes("action_mark_as_read", "Mark finished")
    }
    val bookmarkLabel = if (item.bookmarked) {
        stringRes("action_remove_bookmark", "Remove bookmark")
    } else {
        stringRes("action_bookmark", "Bookmark")
    }

    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = stringRes("downloads_more_actions", "More actions"),
                modifier = Modifier.size(if (compactArtwork) 22.dp else 24.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val close = { expanded = false }
            DownloadItemAction(
                label = stringRes("downloads_item_details", "Details"),
                icon = Icons.Outlined.Info,
                close = close,
                onClick = onDetails,
            )
            if (anime) {
                if (onCast != null) {
                    DownloadItemAction(
                        label = stringRes("action_cast", "Cast"),
                        icon = Icons.Outlined.Cast,
                        close = close,
                        onClick = onCast,
                    )
                }
                DownloadItemAction(
                    label = stringRes("action_play_internally", "Play internally"),
                    icon = Icons.Outlined.PlayArrow,
                    close = close,
                    onClick = { onAlternatePlayer(false) },
                )
                DownloadItemAction(
                    label = stringRes("action_play_externally", "Play externally"),
                    icon = Icons.Outlined.PlayArrow,
                    close = close,
                    onClick = { onAlternatePlayer(true) },
                )
            } else {
                DownloadItemAction(
                    label = stringRes("action_start", "Open"),
                    icon = Icons.Outlined.Book,
                    close = close,
                    onClick = onOpen,
                )
            }
            DownloadItemAction(
                label = progressLabel,
                icon = MaterialSymbols.Rounded.Check,
                close = close,
                onClick = onToggleFinished,
            )
            DownloadItemAction(
                label = bookmarkLabel,
                icon = Icons.Outlined.Bookmark,
                close = close,
                onClick = onToggleBookmark,
            )
            DownloadItemAction(
                label = stringRes("action_delete", "Delete"),
                icon = Icons.Outlined.Delete,
                close = close,
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun DownloadItemAction(
    label: String,
    icon: ImageVector,
    close: () -> Unit,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = {
            close()
            onClick()
        },
    )
}
