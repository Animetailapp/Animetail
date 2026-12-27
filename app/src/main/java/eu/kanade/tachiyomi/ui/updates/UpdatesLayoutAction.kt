package eu.kanade.tachiyomi.ui.updates

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.components.AppBar
import mihon.app.di.appGraph
import tachiyomi.domain.updates.model.UpdatesLayout
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Toolbar button that switches the updates and upcoming releases between cards and compact rows, for anime and manga alike. */
@Composable
internal fun updatesLayoutAction(): AppBar.Action {
    val context = LocalContext.current
    val preference = remember { context.appGraph.updatesPreferences.layout }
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
