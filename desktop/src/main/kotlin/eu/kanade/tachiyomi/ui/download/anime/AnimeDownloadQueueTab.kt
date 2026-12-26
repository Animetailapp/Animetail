package eu.kanade.tachiyomi.ui.download.anime

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 1:1 desktop port of Android's `AnimeDownloadQueueTab`.
 */
@Composable
fun AnimeDownloadQueueTab(
    viewModel: AnimeDownloadQueueViewModel,
    modifier: Modifier = Modifier,
) {
    AnimeDownloadQueueScreen(viewModel = viewModel, modifier = modifier)
}
