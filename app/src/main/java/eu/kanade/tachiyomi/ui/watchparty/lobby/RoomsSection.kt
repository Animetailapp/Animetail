package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.watchparty.components.IconBadge
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.SectionTitle
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

/** @param onOpenView null while there are no rooms to see in another way. */
@Composable
internal fun RoomsTitle(
    isSearching: Boolean,
    onSearchAgain: () -> Unit,
    onOpenView: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    SectionTitle(stringResource(TLMR.strings.watch_party_rooms), modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        if (isSearching) {
            // The size of the button it takes the place of.
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        } else {
            IconButton(onClick = onSearchAgain) {
                Icon(Icons.Outlined.Refresh, stringResource(TLMR.strings.watch_party_search_rooms_again))
            }
        }
        if (onOpenView != null) {
            IconButton(onClick = onOpenView) {
                Icon(Icons.Outlined.Tune, stringResource(TLMR.strings.watch_party_rooms_view))
            }
        }
    }
}

/** The rest of the rooms, some at a time, so what goes below them isn't too far away. */
@Composable
internal fun MoreRooms(count: Int, onShow: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(onClick = onShow, modifier = modifier) {
        Text(pluralStringResource(TLMR.plurals.watch_party_more_rooms, count, count))
    }
}

/** So that hiding a room isn't for good. */
@Composable
internal fun HiddenRooms(count: Int, onShow: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        StepText(pluralStringResource(TLMR.plurals.watch_party_hidden_rooms, count, count), Modifier.weight(1f))
        TextButton(onClick = onShow) { Text(stringResource(TLMR.strings.watch_party_show_hidden_rooms)) }
    }
}

@Composable
internal fun NoRooms(modifier: Modifier = Modifier) {
    PartyCard(modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            IconBadge(Icons.Outlined.Sensors)
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(TLMR.strings.watch_party_rooms_empty),
                    style = MaterialTheme.typography.bodyLarge,
                )
                StepText(stringResource(TLMR.strings.watch_party_rooms_empty_summary))
            }
        }
    }
}
