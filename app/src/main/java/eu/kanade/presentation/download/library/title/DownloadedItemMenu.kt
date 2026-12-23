package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restore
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadedItemTexts
import eu.kanade.tachiyomi.data.download.anime.KeptVideo
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedItemMenu(
    texts: DownloadedItemTexts,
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
    onKeepVideo: (KeptVideo) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val progressAction = if (item.finished) texts.markUnfinished else texts.markFinished
    val bookmarkAction = if (item.bookmarked) texts.removeBookmark else texts.bookmark
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                Icons.Outlined.MoreVert,
                stringResource(TLMR.strings.downloads_more_actions),
                modifier = Modifier.size(if (compactArtwork) 22.dp else 24.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val close = { expanded = false }
            DownloadItemAction(
                stringResource(TLMR.strings.downloads_item_details),
                Icons.Outlined.Info,
                close,
                onDetails,
            )
            if (anime) {
                if (onCast != null) {
                    DownloadItemAction(stringResource(TLMR.strings.action_cast), Icons.Outlined.Cast, close, onCast)
                }
                DownloadItemAction(
                    stringResource(AYMR.strings.action_play_internally),
                    Icons.Outlined.PlayArrow,
                    close,
                ) {
                    onAlternatePlayer(false)
                }
                DownloadItemAction(
                    stringResource(AYMR.strings.action_play_externally),
                    Icons.Outlined.PlayArrow,
                    close,
                ) {
                    onAlternatePlayer(true)
                }
            } else {
                DownloadItemAction(stringResource(texts.openAction), Icons.Outlined.Book, close, onOpen)
            }
            DownloadItemAction(stringResource(progressAction), Icons.Outlined.Check, close, onToggleFinished)
            DownloadItemAction(stringResource(bookmarkAction), Icons.Outlined.Bookmark, close, onToggleBookmark)
            if (item.file?.keptOriginalBytes != null) {
                DownloadItemAction(
                    stringResource(TLMR.strings.downloads_delete_kept_original),
                    Icons.Outlined.DeleteSweep,
                    close,
                ) { onKeepVideo(KeptVideo.CONVERTED) }
                DownloadItemAction(
                    stringResource(TLMR.strings.downloads_restore_kept_original),
                    Icons.Outlined.Restore,
                    close,
                ) { onKeepVideo(KeptVideo.ORIGINAL) }
            }
            DownloadItemAction(stringResource(MR.strings.action_delete), Icons.Outlined.Delete, close, onDelete)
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
