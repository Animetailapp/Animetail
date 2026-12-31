package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import mihon.app.di.appGraph
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.WatchPartyRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** Looks for what the room watches in the search of the app. [ChooseTitleForRoom] brings back what is found there. */
@Composable
internal fun rememberFullSearch(manager: WatchPartyManager): (query: String) -> Unit {
    val navigator = LocalNavigator.current
    return { query ->
        manager.startChoosingTitle()
        navigator.push(GlobalAnimeSearchRoute(query))
    }
}

/** The page of an anime, where a guest who came looking for what the room watches can say that it's this one. */
@Composable
fun ChooseTitleForRoom(animeId: Long, page: @Composable () -> Unit) {
    val manager = LocalContext.current.appGraph.watchPartyManager
    val navigator = LocalNavigator.current
    val isChoosing by manager.isChoosingTitle.collectAsStateWithLifecycle()
    val state by manager.state.collectAsStateWithLifecycle()
    val guest = (state as? WatchPartyState.InRoom)?.takeIf { isChoosing && !it.isHost }
    Column {
        // The bar already stays over the buttons of the system.
        val insets = if (guest == null) Modifier else Modifier.consumeWindowInsets(WindowInsets.navigationBars)
        Box(Modifier.weight(1f).then(insets)) { page() }
        if (guest != null) {
            ChooseTitleBar(
                hostName = guest.hostName,
                onCancel = manager::stopChoosingTitle,
                onChoose = {
                    manager.stopChoosingTitle()
                    manager.chooseAnime(animeId)
                    if (!navigator.popTo { it == WatchPartyRoute }) navigator.push(WatchPartyRoute)
                },
            )
        }
    }
}

@Composable
private fun ChooseTitleBar(hostName: String, onCancel: () -> Unit, onChoose: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.mediumSmall),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Text(
                text = stringResource(TLMR.strings.watch_party_choose_this, hostName),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                TextButton(onClick = onCancel) { Text(stringResource(MR.strings.action_cancel)) }
                Button(onClick = onChoose, modifier = Modifier.weight(1f)) {
                    Text(stringResource(TLMR.strings.watch_party_use_title))
                }
            }
        }
    }
}
