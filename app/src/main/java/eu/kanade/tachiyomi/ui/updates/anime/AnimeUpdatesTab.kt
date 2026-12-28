package eu.kanade.tachiyomi.ui.updates.anime

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.updates.AnimeUpdatesFilterDialog
import eu.kanade.presentation.updates.UpdatesDeleteConfirmationDialog
import eu.kanade.presentation.updates.anime.AnimeUpdateScreen
import eu.kanade.presentation.updates.components.UpdatesDisplaySheet
import eu.kanade.presentation.updates.components.updatesSubtitle
import eu.kanade.tachiyomi.data.connections.discord.DiscordRPCService
import eu.kanade.tachiyomi.data.connections.discord.DiscordScreen
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs
import eu.kanade.tachiyomi.ui.entries.anime.cast.rememberAnimeCastController
import eu.kanade.tachiyomi.ui.home.ShowBottomNavEvent
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.updates.updatesLayoutAction
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.collectLatest
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.EpisodeOptionsDialogRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.UpcomingAnimeRoute
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.domain.updates.model.ReleaseScreen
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
    var showDisplaySheet by remember { mutableStateOf(false) }
    val cast = rememberAnimeCastController()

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

    fun castUpdates(updates: List<AnimeUpdatesItem>) {
        scope.launchIO {
            val episodes = viewModel.castEpisodes(updates)
            if (episodes.isEmpty()) return@launchIO
            withUIContext { cast.send(episodes, onDispatched = { viewModel.toggleAllSelection(false) }) }
        }
    }

    return TabContent(
        titleRes = AYMR.strings.label_anime_updates,
        icon = Icons.Outlined.Tv,
        subtitle = updatesSubtitle(
            lastUpdated = viewModel.lastUpdated,
            newCount = state.newCount,
        ),
        searchEnabled = false,
        content = { contentPadding, _ ->
            AnimeUpdateScreen(
                state = state,
                snackbarHostState = viewModel.snackbarHostState,
                onQuickFilterSelected = viewModel::setQuickFilter,
                onOpenMoreFilters = viewModel::showFilterDialog,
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
                onGroupSelected = viewModel::toggleGroupSelection,
                onOpenEpisode = { updateItem: AnimeUpdatesItem, altPlayer: Boolean ->
                    scope.launchIO {
                        openEpisode(updateItem, altPlayer)
                    }
                },
                onCastClicked = ::castUpdates.takeIf { cast.canSendEpisodes },
            )
            AnimeCastDialogs(cast)

            if (showDisplaySheet) {
                UpdatesDisplaySheet(ReleaseScreen.UPDATES, onDismissRequest = {
                    showDisplaySheet =
                        false
                })
            }

            val onDismissDialog = { viewModel.setDialog(null) }
            when (val dialog = state.dialog) {
                is AnimeUpdatesViewModel.Dialog.FilterSheet -> {
                    AnimeUpdatesFilterDialog(
                        onDismissRequest = onDismissDialog,
                        preferences = viewModel.updatesPreferences,
                    )
                }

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

                        is AnimeUpdatesViewModel.Event.LibraryUpdateTriggered -> {
                            val msg = if (event.started) {
                                MR.strings.updating_library
                            } else {
                                MR.strings.update_already_running
                            }
                            viewModel.snackbarHostState.showSnackbar(context.stringResource(msg))
                        }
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
                AppBar.Action(
                    title = stringResource(MR.strings.action_select_all),
                    icon = Icons.Outlined.SelectAll,
                    onClick = { viewModel.toggleAllSelection(true) },
                ),
                AppBar.Action(
                    title = stringResource(MR.strings.action_select_inverse),
                    icon = Icons.Outlined.FlipToBack,
                    onClick = { viewModel.invertSelection() },
                ),
            )
        } else {
            persistentListOf(
                updatesLayoutAction(ReleaseScreen.UPDATES),
                AppBar.Action(
                    title = stringResource(MR.strings.action_view_upcoming),
                    icon = Icons.Outlined.CalendarMonth,
                    onClick = { navigator.push(UpcomingAnimeRoute) },
                ),
                AppBar.Action(
                    title = stringResource(MR.strings.action_update_library),
                    icon = Icons.Outlined.Refresh,
                    onClick = { viewModel.updateLibrary() },
                ),
                AppBar.OverflowAction(
                    title = stringResource(MR.strings.action_display),
                    onClick = { showDisplaySheet = true },
                ),
            )
        },
        navigateUp = navigateUp,
    )
}
