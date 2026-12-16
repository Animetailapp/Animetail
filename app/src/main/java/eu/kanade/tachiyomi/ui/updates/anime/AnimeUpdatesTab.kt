package eu.kanade.tachiyomi.ui.updates.anime

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.updates.UpdatesDeleteConfirmationDialog
import eu.kanade.presentation.updates.UpdatesGlassActionOrb
import eu.kanade.presentation.updates.anime.AnimeUpdateScreen
import eu.kanade.tachiyomi.data.connections.discord.DiscordRPCService
import eu.kanade.tachiyomi.data.connections.discord.DiscordScreen
import eu.kanade.tachiyomi.ui.home.ShowBottomNavEvent
import eu.kanade.tachiyomi.ui.main.MainActivity
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.collectLatest
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.EpisodeOptionsDialogRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.UpcomingAnimeRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.CalendarMonth
import mihon.icons.materialsymbols.rounded.FlipToBack
import mihon.icons.materialsymbols.rounded.Refresh
import mihon.icons.materialsymbols.rounded.SelectAll
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun animeUpdatesTab(
    context: Context,
    fromMore: Boolean,
): TabContent {
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val viewModel = metroViewModel<AnimeUpdatesViewModel>()
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val navigateUp: (() -> Unit)? = if (fromMore) {
        { navigator.pop() }
    } else {
        null
    }

    suspend fun openEpisode(updateItem: AnimeUpdatesItem, altPlayer: Boolean = false) {
        val playerPreferences = context.appGraph.playerPreferences
        val update = updateItem.update
        val extPlayer = playerPreferences.alwaysUseExternalPlayer().get() != altPlayer
        MainActivity.startPlayerActivity(context, update.animeId, update.episodeId, extPlayer, update.sourceId)
    }

    val selectAllTitle = stringResource(MR.strings.action_select_all)
    val invertSelectionTitle = stringResource(MR.strings.action_select_inverse)
    val viewUpcomingTitle = stringResource(MR.strings.action_view_upcoming)
    val updateLibraryTitle = stringResource(MR.strings.action_update_library)

    return TabContent(
        titleRes = AYMR.strings.label_anime_updates,
        searchEnabled = false,
        content = { contentPadding, _ ->
            AnimeUpdateScreen(
                state = state,
                snackbarHostState = viewModel.snackbarHostState,
                lastUpdated = viewModel.lastUpdated,
                onClickCover = { item -> navigator.push(AnimeRoute(item.update.animeId)) },
                onSelectAll = viewModel::toggleAllSelection,
                onInvertSelection = viewModel::invertSelection,
                onUpdateLibrary = viewModel::updateLibrary,
                onDownloadEpisode = viewModel::downloadEpisodes,
                onMultiBookmarkClicked = viewModel::bookmarkUpdates,
                onMultiFillermarkClicked = viewModel::fillermarkUpdates,
                onMultiMarkAsSeenClicked = viewModel::markUpdatesSeen,
                onMultiDeleteClicked = viewModel::showConfirmDeleteEpisodes,
                onUpdateSelected = viewModel::toggleSelection,
                onOpenEpisode = { updateItem: AnimeUpdatesItem, altPlayer: Boolean ->
                    scope.launchIO {
                        openEpisode(updateItem, altPlayer)
                    }
                },
            )

            val onDismissDialog = { viewModel.setDialog(null) }
            when (val dialog = state.dialog) {
                is AnimeUpdatesViewModel.Dialog.DeleteConfirmation -> {
                    UpdatesDeleteConfirmationDialog(
                        onDismissRequest = onDismissDialog,
                        onConfirm = { viewModel.deleteEpisodes(dialog.toDelete) },
                        isManga = false,
                    )
                }

                is AnimeUpdatesViewModel.Dialog.ShowQualities -> {
                    LaunchedEffect(dialog) {
                        onDismissDialog()
                        navigator.push(
                            EpisodeOptionsDialogRoute(
                                useExternalDownloader = viewModel.useExternalDownloader,
                                episodeTitle = dialog.episodeTitle,
                                episodeId = dialog.episodeId,
                                animeId = dialog.animeId,
                                sourceId = dialog.sourceId,
                            ),
                        )
                    }
                }

                null -> {}
            }

            LaunchedEffect(Unit) {
                // AM (DISCORD) -->
                DiscordRPCService.setScreen(context, DiscordScreen.UPDATES)
                // <-- AM (DISCORD)
                viewModel.events.collectLatest { event ->
                    when (event) {
                        AnimeUpdatesViewModel.Event.InternalError -> viewModel.snackbarHostState.showSnackbar(
                            context.stringResource(
                                MR.strings.internal_error,
                            ),
                        )

                        is AnimeUpdatesViewModel.Event.LibraryUpdateTriggered -> Unit
                    }
                }
            }

            LaunchedEffect(state.selectionMode) {
                resultEventBus.sendResult(result = ShowBottomNavEvent(!state.selectionMode))
            }

            LaunchedEffect(state.isLoading) {
                if (!state.isLoading) {
                    (context as? MainActivity)?.ready = true
                }
            }
            DisposableEffect(Unit) {
                viewModel.resetNewUpdatesCount()

                onDispose {
                    viewModel.resetNewUpdatesCount()
                }
            }
        },
        actions =
        if (state.selected.isNotEmpty()) {
            persistentListOf(
                AppBar.ActionCompose(title = selectAllTitle) {
                    UpdatesGlassActionOrb(
                        title = selectAllTitle,
                        icon = MaterialSymbols.Rounded.SelectAll,
                        onClick = { viewModel.toggleAllSelection(true) },
                    )
                },
                AppBar.ActionCompose(title = invertSelectionTitle) {
                    UpdatesGlassActionOrb(
                        title = invertSelectionTitle,
                        icon = MaterialSymbols.Rounded.FlipToBack,
                        onClick = { viewModel.invertSelection() },
                    )
                },
            )
        } else {
            persistentListOf(
                AppBar.ActionCompose(title = viewUpcomingTitle) {
                    UpdatesGlassActionOrb(
                        title = viewUpcomingTitle,
                        icon = MaterialSymbols.Rounded.CalendarMonth,
                        onClick = { navigator.push(UpcomingAnimeRoute) },
                    )
                },
                AppBar.ActionCompose(title = updateLibraryTitle) {
                    UpdatesGlassActionOrb(
                        title = updateLibraryTitle,
                        icon = MaterialSymbols.Rounded.Refresh,
                        onClick = { viewModel.updateLibrary() },
                    )
                },
            )
        },
        navigateUp = navigateUp,
    )
}
