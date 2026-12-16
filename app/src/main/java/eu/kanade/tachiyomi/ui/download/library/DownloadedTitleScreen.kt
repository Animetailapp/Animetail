package eu.kanade.tachiyomi.ui.download.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.download.library.components.DeleteDownloadSelectionDialog
import eu.kanade.presentation.download.library.components.DownloadSelectionToolbar
import eu.kanade.presentation.download.library.components.DownloadsCastMiniPlayer
import eu.kanade.presentation.download.library.components.DownloadsLoadError
import eu.kanade.presentation.download.library.components.downloadArtworkToolbar
import eu.kanade.presentation.download.library.components.downloadCountText
import eu.kanade.presentation.download.library.components.downloadedItemTexts
import eu.kanade.presentation.download.library.title.DownloadedItems
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun DownloadedTitleScreen(anime: Boolean, id: Long) {
    val viewModel = metroViewModel<DownloadedTitlesViewModel>()
    val navigator = LocalNavigator.current
    val controller = rememberDownloadedTitleController(viewModel, anime, id) {
        navigator.push(if (anime) AnimeRoute(id) else MangaRoute(id))
    }
    val batch = controller.batch
    val details = controller.details
    val gridState = rememberLazyGridState()
    val surface = MaterialTheme.colorScheme.surface

    Scaffold(
        topBar = {
            if (controller.selecting) {
                DownloadSelectionToolbar(
                    count = controller.selected.size,
                    busy = batch.busy,
                    onClear = controller::clearSelection,
                    onSelectAll = controller.selectMissing,
                    onDelete = controller::requestDeleteSelection,
                    onCast = if (anime && batch.castEnabled) controller::castSelection else null,
                    onPlayback = if (anime) controller::playSelection else null,
                    onFinished = controller::finishSelection,
                    onBookmark = controller::bookmarkSelection,
                    texts = downloadedItemTexts(anime),
                )
            } else {
                AppBar(
                    title = stringResource(TLMR.strings.downloads_library_title),
                    modifier = if (details != null) Modifier.downloadArtworkToolbar(gridState, surface) else Modifier,
                    backgroundColor = if (details != null) Color.Transparent else null,
                    navigateUp = { navigator.pop() },
                    actions = {
                        if (controller.canSelectAll) {
                            IconButton(onClick = controller::selectAllVisible, enabled = !batch.busy) {
                                Icon(Icons.Outlined.SelectAll, stringResource(MR.strings.action_select_all))
                            }
                        }
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(batch.snackbar) },
        bottomBar = { batch.castMiniPlayer?.takeUnless { controller.selecting }?.let { DownloadsCastMiniPlayer(it) } },
    ) { padding ->
        val contentPadding = if (details == null) padding else PaddingValues(bottom = padding.calculateBottomPadding())
        Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (controller.state) {
                DownloadsState.Loading -> LoadingScreen()

                DownloadsState.Failed -> DownloadsLoadError(viewModel::retry)

                is DownloadsState.Ready -> if (details == null) {
                    EmptyScreen(TLMR.strings.downloads_library_empty)
                } else {
                    DownloadedItems(
                        details = details,
                        anime = anime,
                        gridState = gridState,
                        toolbarInset = padding.calculateTopPadding(),
                        opening = batch.busy,
                        selected = controller.selected,
                        actions = controller.itemActions,
                        reader = controller.metadataReader,
                        onVisible = controller::onVisible,
                    )
                }
            }
        }
    }
    if (controller.deleteSelection && controller.orderedSelection.isNotEmpty()) {
        DeleteDownloadSelectionDialog(
            title = stringResource(TLMR.strings.downloads_delete_selected),
            summary = downloadCountText(anime, controller.orderedSelection.size),
            onDismiss = controller::dismissDelete,
            onDelete = controller::confirmDelete,
        )
    }
}
