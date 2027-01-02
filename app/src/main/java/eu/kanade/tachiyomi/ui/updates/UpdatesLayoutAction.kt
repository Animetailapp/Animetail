package eu.kanade.tachiyomi.ui.updates

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.updates.components.rememberReleaseList
import tachiyomi.domain.updates.model.ReleaseScreen
import tachiyomi.domain.updates.model.UpdatesLayout
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Toolbar button that switches [screen] between cards and compact rows, for anime and manga alike. */
@Composable
internal fun updatesLayoutAction(screen: ReleaseScreen): AppBar.Action {
    val preference = rememberReleaseList(screen).layout
    val layout by preference.collectAsState()
    val other = layout.other
    return AppBar.Action(
        title = stringResource(
            when (other) {
                UpdatesLayout.CARDS -> TLMR.strings.updates_show_cards
                UpdatesLayout.COMPACT -> TLMR.strings.updates_show_compact
            },
        ),
        icon = when (other) {
            UpdatesLayout.CARDS -> Icons.Outlined.GridView
            UpdatesLayout.COMPACT -> Icons.Outlined.ViewHeadline
        },
        onClick = { preference.set(other) },
    )
}
