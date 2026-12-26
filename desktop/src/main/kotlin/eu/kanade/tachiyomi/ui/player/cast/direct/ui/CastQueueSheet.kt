package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.components.CastSheet
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot

@Composable
fun CastQueueSheet(
    snapshot: CastQueueSnapshot,
    onPlay: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    CastSheet(onDismiss = onDismiss, title = "Queue") {
        CastQueueList(
            snapshot = snapshot,
            onPlay = onPlay,
            onRemove = onRemove,
            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
        )
    }
}
