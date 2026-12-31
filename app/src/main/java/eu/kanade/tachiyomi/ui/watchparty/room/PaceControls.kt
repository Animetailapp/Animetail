package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.data.watchparty.Following
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.watchparty.components.SwitchRow
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** For participants while they watch: whether they keep up with the host, and a way of catching up when they don't. */
@Composable
internal fun PaceControls(state: WatchPartyState.InRoom, manager: WatchPartyManager, modifier: Modifier = Modifier) {
    Column(modifier) {
        KeepUpSwitch(summary = null)
        if (state.following == Following.OwnPace) {
            OutlinedButton(onClick = manager::resumeFollowing, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.watch_party_sync_now))
            }
        }
    }
}

@Composable
internal fun KeepUpSwitch(summary: String? = stringResource(TLMR.strings.watch_party_keep_up_summary)) {
    val context = LocalContext.current
    val keepsUp = remember { context.appGraph.watchPartyPreferences.keepUpWithHost() }
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_keep_up),
        summary = summary,
        isChecked = keepsUp.collectAsState().value,
        onChange = keepsUp::set,
    )
}
