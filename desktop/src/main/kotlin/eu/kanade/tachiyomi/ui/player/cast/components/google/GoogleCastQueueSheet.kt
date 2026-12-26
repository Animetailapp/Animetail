package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastQueueSheet

@Composable
fun GoogleCastQueueSheet(
    snapshot: CastQueueSnapshot,
    onPlay: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    CastQueueSheet(
        snapshot = snapshot,
        onPlay = onPlay,
        onRemove = onRemove,
        onDismiss = onDismiss,
    )
}
