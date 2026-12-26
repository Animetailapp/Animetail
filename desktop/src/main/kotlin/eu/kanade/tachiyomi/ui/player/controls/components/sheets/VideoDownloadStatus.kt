package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 1:1 desktop port of Android's `VideoDownloadStatus` badge indicator.
 */
@Composable
fun VideoDownloadStatusIndicator(
    isDownloaded: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isDownloaded) return
    Icon(
        imageVector = Icons.Default.DownloadDone,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}
