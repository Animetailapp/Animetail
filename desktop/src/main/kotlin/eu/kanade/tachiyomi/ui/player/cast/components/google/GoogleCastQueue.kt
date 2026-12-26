package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastQueueList

@Composable
fun GoogleCastQueue(
    snapshot: CastQueueSnapshot,
    onPlay: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    CastQueueList(
        snapshot = snapshot,
        onPlay = onPlay,
        onRemove = onRemove,
        modifier = modifier,
    )
}
