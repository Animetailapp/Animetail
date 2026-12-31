package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.rememberConnectedCast
import eu.kanade.tachiyomi.ui.watchparty.cast.castEpisode
import eu.kanade.tachiyomi.ui.watchparty.components.KeepItemWhileShown
import eu.kanade.tachiyomi.ui.watchparty.components.OptionTile
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Watches [episode] on the cast device, only while one is connected. */
@Composable
internal fun CastOption(episode: PartyEpisode.Found, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val syncsCast by remember { context.appGraph.watchPartyPreferences.syncCast() }.collectAsState()
    var isSending by remember { mutableStateOf(false) }
    if (!syncsCast || rememberConnectedCast() == ConnectedCast.NONE) return
    if (isSending) KeepItemWhileShown()
    val send: () -> Unit = {
        isSending = true
        scope.launch {
            try {
                castEpisode(context, episode)
            } finally {
                isSending = false
            }
        }
    }
    OptionTile(
        icon = Icons.Outlined.Cast,
        text = stringResource(TLMR.strings.watch_party_watch_on_tv),
        onClick = send.takeUnless { isSending },
        modifier = modifier,
        isInProgress = isSending,
    )
}
