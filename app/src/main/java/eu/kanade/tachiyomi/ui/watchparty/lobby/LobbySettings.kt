package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** The way to the settings, for the bar at the top while there is no room. */
@Composable
internal fun LobbySettingsAction(onClick: () -> Unit) {
    val title = stringResource(TLMR.strings.watch_party_all_settings)
    AppBarActions(persistentListOf(AppBar.Action(title = title, icon = Icons.Outlined.Settings, onClick = onClick)))
}
