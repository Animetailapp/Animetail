package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.Following
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.ui.watchparty.picker.EpisodeChoiceSheet
import eu.kanade.tachiyomi.ui.watchparty.picker.PickerSource
import eu.kanade.tachiyomi.ui.watchparty.picker.VideoPicker
import eu.kanade.tachiyomi.ui.watchparty.picker.rememberRoomVideo
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun HostStep(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    val episode = state.episode as? PartyEpisode.Found
    val others = state.others
    if (state.following == Following.Private) {
        StepText(stringResource(TLMR.strings.watch_party_private))
    } else if (others.isNotEmpty()) {
        val ready = others.count { it.isConnected && (it.status in READY) }
        StepText(stringResource(TLMR.strings.watch_party_ready, ready, others.size))
    }
    if (state.isCasting) {
        StepText(stringResource(TLMR.strings.watch_party_on_tv))
    } else if (episode != null) {
        Column {
            MainActions {
                PlayButton(stringResource(TLMR.strings.watch_party_keep_watching), episode, it)
                ChangeVideo(manager, hasEpisode = true, it)
            }
            Options { tile ->
                DownloadOption(episode, tile)
                CastOption(episode, tile)
            }
        }
        return
    }
    ChangeVideo(manager, hasEpisode = true)
}

/** Side by side with the same height, whatever their texts take. */
@Composable
private fun MainActions(buttons: @Composable (Modifier) -> Unit) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) { buttons(Modifier.weight(1f).fillMaxHeight()) }
}

/** Choosing something else, or leaving the room without a video. */
@Composable
private fun ChangeVideo(manager: WatchPartyManager, hasEpisode: Boolean, modifier: Modifier = Modifier) {
    val navigator = LocalNavigator.current
    val video = rememberRoomVideo(manager)
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var pickedSource by rememberSaveable { mutableStateOf<PickerSource?>(null) }
    FilledTonalButton(
        onClick = { isOpen = true },
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.mediumSmall),
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, Modifier.size(20.dp))
        Text(
            text = stringResource(TLMR.strings.watch_party_change_episode),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = MaterialTheme.padding.small),
        )
    }
    if (isOpen) {
        ChangeVideoSheet(
            hasEpisode = hasEpisode,
            onDismiss = { isOpen = false },
            onPickFrom = {
                isOpen = false
                pickedSource = it
            },
            onOpenSearch = {
                isOpen = false
                navigator.push(GlobalAnimeSearchRoute(""))
            },
            onStop = {
                isOpen = false
                manager.stopWatching()
            },
        )
    }
    pickedSource?.let { source ->
        VideoPicker(
            startsAt = source,
            onDismiss = { pickedSource = null },
            onChoose = {
                pickedSource = null
                video.put(it)
            },
        )
    }
}

@Composable
internal fun PlannedHostStep(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    val episode = state.episode as? PartyEpisode.Planned
    val planned = state.room.planned
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    if (episode != null && planned != null) {
        val video = rememberRoomVideo(manager)
        MainActions {
            Button(
                onClick = { isChoosing = true },
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(horizontal = MaterialTheme.padding.mediumSmall),
                modifier = it.heightIn(min = 56.dp),
            ) {
                Text(stringResource(TLMR.strings.watch_party_choose_episode), textAlign = TextAlign.Center)
            }
            ChangeVideo(manager, hasEpisode = false, it)
        }
        if (isChoosing) {
            EpisodeChoiceSheet(
                anime = PartyAnime(episode.animeId, planned.title, episode.sourceName, episode.cover),
                onDismiss = { isChoosing = false },
                onChoose = {
                    isChoosing = false
                    video.put(it)
                },
                allowsOnlyTitle = false,
            )
        }
    } else {
        ChangeVideo(manager, hasEpisode = false)
    }
}

private val READY = setOf(PlayerStatus.Playing, PlayerStatus.Paused)
