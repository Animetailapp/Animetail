package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.ui.player.controls.components.dialogs.EpisodeListDialog
import eu.kanade.tachiyomi.ui.player.controls.components.dialogs.EpisodeListEntry

@Composable
fun PlayerDialogs(
    showEpisodeList: Boolean,
    currentEpisodeId: Long,
    episodes: List<EpisodeListEntry>,
    onBookmarkClicked: (Long, Boolean) -> Unit,
    onFillermarkClicked: (Long, Boolean) -> Unit,
    onEpisodeClicked: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    if (showEpisodeList) {
        EpisodeListDialog(
            currentEpisodeId = currentEpisodeId,
            episodes = episodes,
            onBookmarkClicked = onBookmarkClicked,
            onFillermarkClicked = onFillermarkClicked,
            onEpisodeClicked = onEpisodeClicked,
            onDismissRequest = onDismiss,
        )
    }
}
