package eu.kanade.tachiyomi.ui.download.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import eu.kanade.presentation.download.library.components.DownloadsCastMiniPlayer
import eu.kanade.presentation.download.library.title.DownloadItemActions
import eu.kanade.presentation.download.library.title.DownloadItemMetadataReader
import eu.kanade.presentation.download.library.title.DownloadedItems
import eu.kanade.presentation.download.library.title.DownloadedTitleDetails

/**
 * 1:1 desktop port of Android's `DownloadedTitleScreen`, wired to [DownloadedItems].
 */
@Composable
fun DownloadedTitleScreen(
    details: DownloadedTitleDetails,
    anime: Boolean,
    controller: DownloadedTitleController,
    actions: DownloadItemActions,
    reader: DownloadItemMetadataReader = DownloadItemMetadataReader.defaultLocal(),
    onOpenCastSheet: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val selectedIds by controller.selectedIds.collectAsState()
    Column(modifier = modifier.fillMaxSize()) {
        DownloadedItems(
            details = details,
            anime = anime,
            selected = selectedIds,
            actions = actions,
            reader = reader,
        )
        DownloadsCastMiniPlayer(onOpenCastSheet = onOpenCastSheet)
    }
}
