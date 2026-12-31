package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisodeDownload
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.ui.watchparty.components.ActionRow
import eu.kanade.tachiyomi.ui.watchparty.components.InfoPill
import eu.kanade.tachiyomi.ui.watchparty.components.OptionTile
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.EpisodeOptionsDialogRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Offers to download [episode] first, so a slow connection doesn't leave this device behind the others. */
@Composable
internal fun DownloadOption(episode: PartyEpisode.Found, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val download = LocalContext.current.appGraph.partyEpisodeDownload
    when (val current = rememberDownload(episode)) {
        // It's told beside the title, see [DownloadedMark].
        null, is PartyEpisodeDownload.State.Downloaded -> Unit

        is PartyEpisodeDownload.State.NotDownloaded ->
            DownloadChoices(episode, modifier, onStart = { scope.launch { download.start(episode.episodeId) } })

        is PartyEpisodeDownload.State.Downloading ->
            OptionTile(
                icon = Icons.Outlined.Download,
                text = stringResource(TLMR.strings.watch_party_downloading, current.percentage),
                onClick = { download.cancel(episode.episodeId) },
                modifier = modifier,
                summary = stringResource(MR.strings.action_cancel),
                isInProgress = true,
            )
    }
}

/** Tells that [episode] doesn't need the network, once it's downloaded. */
@Composable
internal fun DownloadedMark(episode: PartyEpisode.Found) {
    if (rememberDownload(episode) !is PartyEpisodeDownload.State.Downloaded) return
    InfoPill(Icons.Outlined.DownloadDone, stringResource(TLMR.strings.watch_party_downloaded))
}

@Composable
private fun rememberDownload(episode: PartyEpisode.Found): PartyEpisodeDownload.State? {
    val download = LocalContext.current.appGraph.partyEpisodeDownload
    return remember(episode.episodeId) { download.state(episode.animeId, episode.episodeId) }
        .collectAsState(null).value
}

/** Right away with what the settings say, or choosing the server or another app first. */
@Composable
private fun DownloadChoices(episode: PartyEpisode.Found, modifier: Modifier, onStart: () -> Unit) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    var isOpen by rememberSaveable { mutableStateOf(false) }
    fun openOptions(isExternal: Boolean) {
        isOpen = false
        scope.launch {
            val anime = context.appGraph.getAnime.await(episode.animeId) ?: return@launch
            val stored = context.appGraph.getEpisode.await(episode.episodeId) ?: return@launch
            navigator.push(EpisodeOptionsDialogRoute(isExternal, stored.name, stored.id, anime.id, anime.source))
        }
    }
    OptionTile(
        icon = Icons.Outlined.Download,
        text = stringResource(MR.strings.action_download),
        onClick = { isOpen = true },
        modifier = modifier,
        summary = stringResource(TLMR.strings.watch_party_download_why),
    )
    if (!isOpen) return
    PartySheet(
        title = stringResource(TLMR.strings.watch_party_download),
        subtitle = stringResource(TLMR.strings.watch_party_download_help),
        onDismissRequest = { isOpen = false },
    ) {
        ActionRow(
            icon = Icons.Outlined.Download,
            title = stringResource(TLMR.strings.watch_party_download_automatic),
            summary = stringResource(TLMR.strings.watch_party_download_automatic_summary),
            onClick = {
                isOpen = false
                onStart()
            },
        )
        ActionRow(
            icon = Icons.Outlined.Dns,
            title = stringResource(TLMR.strings.watch_party_download_server),
            summary = stringResource(TLMR.strings.watch_party_download_server_summary),
            onClick = { openOptions(isExternal = false) },
        )
        ActionRow(
            icon = Icons.AutoMirrored.Outlined.OpenInNew,
            title = stringResource(TLMR.strings.watch_party_download_external),
            summary = stringResource(TLMR.strings.watch_party_download_external_summary),
            onClick = { openOptions(isExternal = true) },
        )
    }
}

/** Something that is taking a while. */
@Composable
internal fun CancelableStep(text: String, onCancel: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepText(text, Modifier.weight(1f))
        TextButton(onClick = onCancel) { Text(stringResource(MR.strings.action_cancel)) }
    }
}

@Composable
internal fun StepText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
