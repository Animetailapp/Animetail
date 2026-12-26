package eu.kanade.tachiyomi.ui.entries.anime.cast

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.download.library.components.DownloadsCastMiniPlayer

@Composable
fun AnimeCastMiniPlayer(
    onOpenCastSheet: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    DownloadsCastMiniPlayer(
        onOpenCastSheet = onOpenCastSheet,
        modifier = modifier,
    )
}
