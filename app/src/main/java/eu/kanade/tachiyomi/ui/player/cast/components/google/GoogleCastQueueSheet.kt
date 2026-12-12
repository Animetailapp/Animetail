package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueActions
import eu.kanade.tachiyomi.ui.player.cast.components.queue.castQueueSections

/** The Google Cast receiver's queue in play order, with what already played folded away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GoogleCastQueueSheet(client: RemoteMediaClient?, castManager: CastManager, onDismiss: () -> Unit) {
    val queue = rememberGoogleCastQueue(client, castManager)
    var showPlayed by rememberSaveable { mutableStateOf(false) }
    val actions = CastQueueActions(
        onPlay = { castManager.jumpToQueueItem(it.id) },
        onMove = { entry, index -> castManager.moveQueueItem(entry.id, index) },
        onRemove = { castManager.removeQueueItem(it.id) },
        onForget = { castManager.forgetQueueItem(it.id) },
        onRequeue = { castManager.requeueItem(it.id) },
        onRestore = { castManager.restoreQueueItem(it.id) },
        onPlayRemoved = { castManager.playRemovedQueueItem(it.id) },
    )
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            castQueueSections(queue, actions, showPlayed, onToggleHistory = { showPlayed = !showPlayed })
        }
    }
}
