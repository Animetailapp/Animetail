package eu.kanade.tachiyomi.ui.watchparty.picker

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

/**
 * Keeps a list at its top until the user moves it. By itself it follows the item it had first, so whatever arrives
 * before that one would stay hidden above.
 *
 * @param entries those in the list now.
 */
@Composable
internal fun StartsAtTop(query: String, entries: Any, list: ScrollableState, toTop: () -> Unit) {
    var isMoved by remember(query) { mutableStateOf(false) }
    LaunchedEffect(query, list) {
        snapshotFlow { list.isScrollInProgress }.first { it }
        isMoved = true
    }
    val shown = remember(query, entries) { Any() }
    var placed by remember { mutableStateOf<Any?>(null) }
    SideEffect {
        if (shown === placed) return@SideEffect
        placed = shown
        if (!isMoved) toTop()
    }
}
