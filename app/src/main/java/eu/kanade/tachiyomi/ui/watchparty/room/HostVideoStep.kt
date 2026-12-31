package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import eu.kanade.tachiyomi.data.watchparty.SavingState
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.sharing.HostVideo
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.watchparty.components.OptionTile
import eu.kanade.tachiyomi.util.formatBinarySize
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** Watching from the device of the host, or keeping its file, for whoever doesn't have the episode. */
@Composable
internal fun HostVideoStep(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    val context = LocalContext.current
    val watch = stringResource(TLMR.strings.watch_party_watch_from_host, state.hostName)
    when (val video = state.hostVideo) {
        is HostVideo.NotAsked ->
            WatchButton(watch, manager::askForVideo)

        is HostVideo.Waiting -> CancelableStep(
            text = stringResource(TLMR.strings.watch_party_waiting_video, state.hostName),
            onCancel = manager::stopAskingForVideo,
        )

        is HostVideo.Refused -> StepText(stringResource(TLMR.strings.watch_party_video_refused, state.hostName))

        is HostVideo.Available -> Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
            WatchButton(watch) {
                context.startActivity(PlayerActivity.newStreamIntent(context, video.request))
            }
            video.fileSizeBytes?.let { SavingStep(state.saving, it, manager::saveHostVideo, manager::cancelSaving) }
        }
    }
}

/** The same for whoever also has the episode, so it's only one more option. */
@Composable
internal fun HostVideoOption(state: WatchPartyState.InRoom, manager: WatchPartyManager, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon = Icons.Outlined.Devices
    val watch = stringResource(TLMR.strings.watch_party_watch_from_host, state.hostName)
    when (val video = state.hostVideo) {
        is HostVideo.NotAsked -> OptionTile(icon, watch, manager::askForVideo, modifier)

        is HostVideo.Waiting -> OptionTile(
            icon = icon,
            text = stringResource(TLMR.strings.watch_party_waiting_video, state.hostName),
            onClick = manager::stopAskingForVideo,
            modifier = modifier,
            summary = stringResource(MR.strings.action_cancel),
            isInProgress = true,
        )

        is HostVideo.Refused -> OptionTile(
            icon = icon,
            text = stringResource(TLMR.strings.watch_party_video_refused, state.hostName),
            onClick = null,
            modifier = modifier,
        )

        is HostVideo.Available -> {
            OptionTile(
                icon = icon,
                text = watch,
                onClick = { context.startActivity(PlayerActivity.newStreamIntent(context, video.request)) },
                modifier = modifier,
            )
            video.fileSizeBytes?.let { SavingOption(state.saving, it, manager, modifier) }
        }
    }
}

@Composable
private fun SavingOption(saving: SavingState, sizeBytes: Long, manager: WatchPartyManager, modifier: Modifier) {
    val isCopying = saving is SavingState.Copying
    OptionTile(
        icon = Icons.Outlined.Save,
        text = if (saving is SavingState.Copying) {
            stringResource(TLMR.strings.watch_party_saving, saving.percentage)
        } else {
            stringResource(TLMR.strings.watch_party_save, formatBinarySize(sizeBytes))
        },
        onClick = if (isCopying) manager::cancelSaving else manager::saveHostVideo,
        modifier = modifier,
        summary = when (saving) {
            is SavingState.Copying -> stringResource(MR.strings.action_cancel)
            is SavingState.Failed -> stringResource(TLMR.strings.watch_party_saving_failed)
            is SavingState.None -> null
        },
        isInProgress = isCopying,
    )
}

/** Opens the video this user asked for as soon as the host accepts, so that nobody has to ask twice. */
@Composable
internal fun OpenAcceptedVideo(manager: WatchPartyManager) {
    val context = LocalContext.current
    val request by manager.hostVideoToOpen.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(request) {
        val accepted = request ?: return@LaunchedEffect
        lifecycle.withResumed {
            manager.onHostVideoOpened()
            context.startActivity(PlayerActivity.newStreamIntent(context, accepted))
        }
    }
}

@Composable
private fun WatchButton(text: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SavingStep(saving: SavingState, sizeBytes: Long, onSave: () -> Unit, onCancel: () -> Unit) {
    if (saving is SavingState.Copying) {
        CancelableStep(stringResource(TLMR.strings.watch_party_saving, saving.percentage), onCancel)
        return
    }
    if (saving is SavingState.Failed) StepText(stringResource(TLMR.strings.watch_party_saving_failed))
    TextButton(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(TLMR.strings.watch_party_save, formatBinarySize(sizeBytes)))
    }
}
