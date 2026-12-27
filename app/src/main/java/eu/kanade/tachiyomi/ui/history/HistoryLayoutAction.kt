package eu.kanade.tachiyomi.ui.history

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.domain.history.HistoryLayout
import eu.kanade.presentation.components.AppBar
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Toolbar button that switches between the detailed and the compact history, for anime and manga alike. */
@Composable
internal fun historyLayoutAction(): AppBar.Action {
    val context = LocalContext.current
    val preference = remember { context.appGraph.uiPreferences.historyLayout }
    val layout by preference.collectAsState()
    return when (layout.other) {
        HistoryLayout.Compact -> AppBar.Action(
            title = stringResource(TLMR.strings.history_layout_compact),
            icon = Icons.Outlined.ViewHeadline,
            onClick = { preference.set(HistoryLayout.Compact) },
        )

        HistoryLayout.Detailed -> AppBar.Action(
            title = stringResource(TLMR.strings.history_layout_detailed),
            icon = Icons.Outlined.ViewAgenda,
            onClick = { preference.set(HistoryLayout.Detailed) },
        )
    }
}
