package eu.kanade.presentation.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import eu.kanade.domain.history.HistoryContent
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.history.components.HistorySelectionBar
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.collectAsState

/** History of one media type: loading and empty states, or the carousel and day timeline. */
@Composable
fun HistoryScreen(
    content: HistoryContent?,
    media: HistoryMedia,
    searchQuery: String?,
    snackbarHostState: SnackbarHostState,
    actions: HistoryActions,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val layout by remember { context.appGraph.uiPreferences.historyLayout }.collectAsState()
    val layoutDirection = LocalLayoutDirection.current
    val selection = rememberHistorySelection(content)
    BackHandler(enabled = selection.isActive, onBack = selection::clear)

    // The tabbed parent already sits below the status bar and toolbar; the default insets added a blank band on top.
    // It also paints the hero art behind the pages, which an opaque container would hide.
    Scaffold(
        bottomBar = {
            HistorySelectionBar(
                selection = selection,
                media = media,
                actions = actions,
                bottomInset = contentPadding.calculateBottomPadding(),
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
            )
        },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { scaffoldPadding ->
        when {
            content == null -> LoadingScreen(Modifier.padding(contentPadding))

            content.isEmpty -> EmptyScreen(
                stringRes = if (searchQuery.isNullOrEmpty()) media.emptyStateText else MR.strings.no_results_found,
                modifier = Modifier.padding(contentPadding),
            )

            else -> HistoryList(
                content = content,
                media = media,
                layout = layout,
                showContinue = searchQuery.isNullOrEmpty(),
                actions = actions,
                selection = selection,
                contentPadding = PaddingValues(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    end = contentPadding.calculateEndPadding(layoutDirection),
                    top = contentPadding.calculateTopPadding(),
                    bottom = maxOf(
                        contentPadding.calculateBottomPadding(),
                        scaffoldPadding.calculateBottomPadding(),
                    ),
                ),
            )
        }
    }
}
