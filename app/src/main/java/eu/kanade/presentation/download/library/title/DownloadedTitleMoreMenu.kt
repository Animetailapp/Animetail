package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import eu.kanade.presentation.download.library.components.DownloadsFilterOption
import eu.kanade.tachiyomi.data.download.anime.KeptVideo
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedTitleMoreMenu(
    opening: Boolean,
    onDeleteFinished: (() -> Unit)?,
    onDeleteAll: () -> Unit,
    onKeepVideos: ((KeptVideo) -> Unit)?,
    accent: Color,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = !opening) {
            Icon(Icons.Outlined.MoreVert, stringResource(TLMR.strings.downloads_more_actions), tint = accent)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val close = { expanded = false }
            if (onDeleteFinished != null) {
                DownloadsFilterOption(
                    stringResource(TLMR.strings.downloads_delete_finished),
                    close,
                    onClick = onDeleteFinished,
                )
            }
            DownloadsFilterOption(stringResource(TLMR.strings.downloads_delete_all), close, onClick = onDeleteAll)
            if (onKeepVideos != null) {
                DownloadsFilterOption(stringResource(TLMR.strings.downloads_delete_kept_originals), close) {
                    onKeepVideos(KeptVideo.CONVERTED)
                }
                DownloadsFilterOption(stringResource(TLMR.strings.downloads_restore_kept_originals), close) {
                    onKeepVideos(KeptVideo.ORIGINAL)
                }
            }
        }
    }
}
