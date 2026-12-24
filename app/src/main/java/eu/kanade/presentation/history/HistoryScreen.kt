package eu.kanade.presentation.history

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import eu.kanade.domain.history.HistoryContent
import eu.kanade.domain.history.HistoryMedia
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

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
    // The tabbed parent already sits below the status bar and toolbar; the default insets added a blank band on top.
    // It also paints the hero art behind the pages, which an opaque container would hide.
    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
            )
        },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { _ ->
        when {
            content == null -> LoadingScreen(Modifier.padding(contentPadding))

            content.isEmpty -> EmptyScreen(
                stringRes = if (searchQuery.isNullOrEmpty()) media.emptyStateText else MR.strings.no_results_found,
                modifier = Modifier.padding(contentPadding),
            )

            else -> HistoryList(
                content = content,
                media = media,
                showContinue = searchQuery.isNullOrEmpty(),
                actions = actions,
                contentPadding = contentPadding,
            )
        }
    }
}
