package eu.kanade.tachiyomi.ui.download.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.download.library.catalog.DeleteDownloadedTitlesDialog
import eu.kanade.presentation.download.library.catalog.DownloadFeatureCarousel
import eu.kanade.presentation.download.library.catalog.DownloadMediaTabs
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesGrid
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesOverflowMenu
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesSearchBar
import eu.kanade.presentation.download.library.components.DownloadSelectionToolbar
import eu.kanade.presentation.download.library.components.DownloadsCastMiniPlayer
import eu.kanade.presentation.download.library.components.DownloadsLoadError
import eu.kanade.presentation.download.library.components.downloadArtworkToolbar
import eu.kanade.presentation.download.library.components.downloadedItemTexts
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.DownloadedTitleRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun DownloadedTitlesScreen(initialAnime: Boolean) {
    val viewModel = metroViewModel<DownloadedTitlesViewModel>()
    val navigator = LocalNavigator.current
    val controller = rememberDownloadedTitlesController(viewModel, initialAnime)
    val anime = controller.anime
    val tabState = rememberSaveableStateHolder()

    tabState.SaveableStateProvider(anime) {
        val state by viewModel.titles(anime).collectAsStateWithLifecycle()
        val titles = (state as? DownloadsState.Ready)?.data?.titles
        val featured = remember(titles) { titles.orEmpty().sortedByDescending { it.count }.take(5) }
        val showArtwork = featured.isNotEmpty() && controller.query == null
        val gridState = rememberLazyGridState()
        val surface = MaterialTheme.colorScheme.surface
        val tabs: @Composable () -> Unit = {
            DownloadMediaTabs(
                anime = anime,
                enabled = controller.tabsEnabled,
                followsCarousel = showArtwork,
                onSelect = controller::selectMedia,
            )
            if (controller.loadingIndicator) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        val openTitle = { id: Long -> navigator.push(DownloadedTitleRoute(anime, id)) }

        Scaffold(
            snackbarHost = { SnackbarHost(controller.batch.snackbar) },
            bottomBar = {
                controller.batch.castMiniPlayer?.takeUnless {
                    controller.selecting
                }?.let { DownloadsCastMiniPlayer(it) }
            },
            topBar = {
                if (controller.selecting) {
                    DownloadSelectionToolbar(
                        count = controller.selected.size,
                        busy = controller.batch.busy,
                        onClear = controller::clearSelection,
                        onSelectAll = controller.selectMissing,
                        onDelete = controller::requestDeleteSelected,
                        onCast = if (anime && controller.batch.castEnabled) controller::castSelection else null,
                        onPlayback = if (anime) controller::playSelection else null,
                        onFinished = controller::finishSelection,
                        texts = downloadedItemTexts(anime),
                    )
                } else {
                    DownloadedTitlesSearchBar(
                        query = controller.query,
                        onQueryChange = {
                            if ((controller.query == null) != (it == null)) gridState.requestScrollToItem(0)
                            controller.changeQuery(it)
                        },
                        queued = controller.queued,
                        overArtwork = showArtwork,
                        modifier = if (showArtwork) Modifier.downloadArtworkToolbar(gridState, surface) else Modifier,
                        onNavigateUp = { navigator.pop() },
                        onOpenQueue = { navigator.push(DownloadQueueRoute) },
                    ) {
                        DownloadedTitlesOverflowMenu(
                            castConnected = controller.batch.castConnected,
                            onCast = controller.batch::openCast,
                            refreshEnabled = controller.canRefresh,
                            selectAllEnabled = controller.canSelectAll,
                            deleteAllEnabled = controller.canDeleteAll,
                            onRefresh = controller::refresh,
                            onSelectAll = controller::selectAllVisible,
                            onDeleteAll = controller::requestDeleteAll,
                        )
                    }
                }
            },
        ) { padding ->
            val contentPadding = if (showArtwork) PaddingValues(bottom = padding.calculateBottomPadding()) else padding
            Column(Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding)) {
                if (!showArtwork) tabs()
                when (val result = state) {
                    DownloadsState.Loading -> LoadingScreen()

                    DownloadsState.Failed -> DownloadsLoadError(viewModel::retry)

                    is DownloadsState.Ready -> DownloadedTitlesGrid(
                        catalog = result.data,
                        gridState = gridState,
                        anime = anime,
                        search = controller.query.orEmpty(),
                        onResetSearch = {
                            if (controller.query != null) gridState.requestScrollToItem(0)
                            controller.changeQuery(null)
                        },
                        onOpenQueue = { navigator.push(DownloadQueueRoute) },
                        onRecalculate = { viewModel.recalculate(anime) },
                        onTitle = openTitle,
                        selected = controller.selected,
                        onToggle = controller::toggle,
                        onCatalog = controller::onCatalog,
                        carousel = if (showArtwork) {
                            {
                                DownloadFeatureCarousel(
                                    titles = featured,
                                    anime = anime,
                                    selected = controller.selected,
                                    onTitle = { id ->
                                        if (controller.selecting) controller.toggle(id) else openTitle(id)
                                    },
                                    onSelect = controller::toggle,
                                )
                            }
                        } else {
                            null
                        },
                        mediaTabs = tabs,
                    )
                }
            }
        }
    }
    if (controller.deleteTargets.isNotEmpty()) {
        DeleteDownloadedTitlesDialog(
            targets = controller.deleteTargets,
            deletingAll = controller.deletingAll,
            anime = anime,
            onDismiss = controller::dismissDelete,
            onDelete = controller::confirmDelete,
        )
    }
}
