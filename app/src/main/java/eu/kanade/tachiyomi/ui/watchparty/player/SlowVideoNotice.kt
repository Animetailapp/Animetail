package eu.kanade.tachiyomi.ui.watchparty.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.SyncDisabled
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.sync.SlowVideoHelp
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.delay
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Duration.Companion.seconds

/** Tells the user that the video doesn't keep up, with what can be done about it. */
@Composable
internal fun SlowVideoNotice(
    help: Set<SlowVideoHelp>,
    manager: WatchPartyManager,
    onChangeServer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        delay(SHOWN_TIME)
        manager.onSlowVideoAnswered()
    }
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = CardShape,
    ) {
        Column(
            modifier = Modifier.padding(MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
            ) {
                Icon(Icons.Outlined.SlowMotionVideo, contentDescription = null, Modifier.size(24.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(TLMR.strings.watch_party_slow_video),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(TLMR.strings.watch_party_slow_video_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = manager::onSlowVideoAnswered) {
                    Icon(Icons.Outlined.Close, stringResource(MR.strings.action_close), Modifier.size(20.dp))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                help.forEach { option ->
                    FilledTonalButton(
                        onClick = {
                            manager.onSlowVideoAnswered()
                            when (option) {
                                SlowVideoHelp.OtherServer -> onChangeServer()

                                SlowVideoHelp.Download -> {
                                    manager.downloadOpenEpisode()
                                    context.toast(TLMR.strings.watch_party_slow_download_started)
                                }

                                SlowVideoHelp.OwnPace -> {
                                    manager.stopKeepingUp()
                                    context.toast(TLMR.strings.watch_party_slow_own_pace_set)
                                }
                            }
                        },
                    ) {
                        Icon(option.icon(), contentDescription = null, Modifier.size(18.dp))
                        Text(stringResource(option.label()), Modifier.padding(start = MaterialTheme.padding.small))
                    }
                }
            }
        }
    }
}

/** Enough to read it without covering the video for long. */
private val SHOWN_TIME = 20.seconds

private fun SlowVideoHelp.icon() = when (this) {
    SlowVideoHelp.OtherServer -> Icons.Outlined.Dns
    SlowVideoHelp.Download -> Icons.Outlined.Download
    SlowVideoHelp.OwnPace -> Icons.Outlined.SyncDisabled
}

private fun SlowVideoHelp.label() = when (this) {
    SlowVideoHelp.OtherServer -> TLMR.strings.watch_party_slow_other_server
    SlowVideoHelp.Download -> TLMR.strings.watch_party_slow_download
    SlowVideoHelp.OwnPace -> TLMR.strings.watch_party_slow_own_pace
}
