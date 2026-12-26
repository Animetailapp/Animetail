package eu.kanade.tachiyomi.ui.download.manga

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 1:1 desktop port of Android's `MangaDownloadQueueTab`.
 */
@Composable
fun MangaDownloadQueueTab(
    viewModel: MangaDownloadQueueViewModel,
    modifier: Modifier = Modifier,
) {
    MangaDownloadQueueScreen(viewModel = viewModel, modifier = modifier)
}
