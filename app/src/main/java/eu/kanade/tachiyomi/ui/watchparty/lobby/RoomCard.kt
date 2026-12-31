package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.open.LobbyRoom
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.rememberFoundCover
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** @param onDetails also with a long press. A full room only has that. */
@Composable
internal fun RoomCard(
    room: LobbyRoom,
    isCompact: Boolean,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier,
    onDetails: (() -> Unit)? = null,
    onHide: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val search = rememberFoundCover(room.anime)
    val isLoading = room.isAsking || search.isSearching
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = if (isCompact) MaterialTheme.shapes.large else CardShape,
        color = colors.surfaceContainer,
        border = BorderStroke(1.5.dp, colors.primary).takeIf { room.friend != null },
    ) {
        Box {
            RoomBackdrop(search.cover, Modifier.matchParentSize())
            val open = Modifier.combinedClickable(
                enabled = !room.isFull || onDetails != null,
                onClick = if (room.isFull && onDetails != null) onDetails else onJoin,
                onLongClickLabel = stringResource(TLMR.strings.watch_party_see_details),
                onLongClick = onDetails,
            )
            if (isCompact) {
                CompactRoom(room, search.cover, isLoading, onJoin, onDetails, onHide, open)
            } else {
                ExtendedRoom(room, search.cover, isLoading, onJoin, open)
                // Over the corner, so its touch area doesn't push the title down.
                RoomMenu(onDetails, onHide, Modifier.align(Alignment.TopEnd))
            }
        }
    }
}
