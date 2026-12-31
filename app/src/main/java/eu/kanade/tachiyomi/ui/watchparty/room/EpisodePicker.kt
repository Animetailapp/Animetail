package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.data.watchparty.Following
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.watchparty.components.ActionRow
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.icon
import eu.kanade.tachiyomi.ui.watchparty.components.text
import eu.kanade.tachiyomi.ui.watchparty.picker.PickerSource
import eu.kanade.tachiyomi.ui.watchparty.picker.RecentAnimeRow
import eu.kanade.tachiyomi.ui.watchparty.picker.RoomVideo
import eu.kanade.tachiyomi.ui.watchparty.picker.VideoPicker
import eu.kanade.tachiyomi.ui.watchparty.picker.rememberRoomVideo
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** For a host who hasn't chosen anything yet, or took out what there was. */
@Composable
internal fun EpisodePicker(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    val video = rememberRoomVideo(manager)
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
        Text(stringResource(TLMR.strings.watch_party_pick), style = MaterialTheme.typography.titleMedium)
        StepText(stringResource(TLMR.strings.watch_party_pick_help))
        if (state.following == Following.NotShared) {
            OutlinedButton(onClick = manager::shareAgain, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.watch_party_share_again))
            }
        }
        RecentAnimeRow(onChoose = { video.put(it) })
        Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
            PickButton(PickerSource.Library, video, Modifier.weight(1f))
            PickButton(PickerSource.Search, video, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PickButton(source: PickerSource, video: RoomVideo, modifier: Modifier) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    FilledTonalButton(onClick = { isOpen = true }, modifier = modifier) {
        Icon(source.icon, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(source.text), Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
    if (isOpen) {
        VideoPicker(
            startsAt = source,
            onDismiss = { isOpen = false },
            onChoose = {
                isOpen = false
                video.put(it)
            },
        )
    }
}

/**
 * Where to look for something else to watch, or nothing for now.
 *
 * @param hasEpisode false when the room only has a title, as there is no video to take out.
 */
@Composable
internal fun ChangeVideoSheet(
    hasEpisode: Boolean,
    onDismiss: () -> Unit,
    onPickFrom: (PickerSource) -> Unit,
    onOpenSearch: () -> Unit,
    onStop: () -> Unit,
) {
    PartySheet(
        title = stringResource(TLMR.strings.watch_party_change_episode),
        subtitle = stringResource(TLMR.strings.watch_party_change_help),
        onDismissRequest = onDismiss,
    ) {
        Column {
            ActionRow(
                icon = PickerSource.Recent.icon,
                title = stringResource(TLMR.strings.watch_party_change_history),
                summary = stringResource(TLMR.strings.watch_party_change_history_summary),
                onClick = { onPickFrom(PickerSource.Recent) },
            )
            ActionRow(
                icon = PickerSource.Library.icon,
                title = stringResource(TLMR.strings.watch_party_change_library),
                summary = stringResource(TLMR.strings.watch_party_change_library_summary),
                onClick = { onPickFrom(PickerSource.Library) },
            )
            ActionRow(
                icon = PickerSource.Search.icon,
                title = stringResource(TLMR.strings.watch_party_change_search),
                summary = stringResource(TLMR.strings.watch_party_change_search_summary),
                onClick = { onPickFrom(PickerSource.Search) },
            )
            ActionRow(
                icon = Icons.Outlined.TravelExplore,
                title = stringResource(TLMR.strings.watch_party_change_explore),
                summary = stringResource(TLMR.strings.watch_party_change_explore_summary),
                onClick = onOpenSearch,
            )
            HorizontalDivider(Modifier.padding(vertical = MaterialTheme.padding.small))
            ActionRow(
                icon = Icons.Outlined.StopCircle,
                title = stringResource(
                    if (hasEpisode) TLMR.strings.watch_party_stop_watching else TLMR.strings.watch_party_remove_title,
                ),
                summary = stringResource(TLMR.strings.watch_party_stop_watching_summary),
                onClick = onStop,
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}
