package eu.kanade.presentation.entries.manga.components

import androidx.compose.runtime.Composable
import com.animetail.desktop.download.DownloadTask
import eu.kanade.presentation.entries.anime.components.DownloadStatusIcon

@Composable
fun ChapterDownloadIndicator(
    isDownloaded: Boolean,
    task: DownloadTask?,
    onClick: () -> Unit,
) {
    DownloadStatusIcon(
        isDownloaded = isDownloaded,
        task = task,
        onClick = onClick,
    )
}
