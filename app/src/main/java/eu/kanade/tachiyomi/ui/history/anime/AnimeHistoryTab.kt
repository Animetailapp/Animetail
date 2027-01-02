package eu.kanade.tachiyomi.ui.history.anime

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistoryDeleteAllDialog
import eu.kanade.presentation.history.HistoryScreen
import eu.kanade.tachiyomi.data.connections.discord.DiscordRPCService
import eu.kanade.tachiyomi.data.connections.discord.DiscordScreen
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialog
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialogScreenModel
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs
import eu.kanade.tachiyomi.ui.entries.anime.cast.rememberAnimeCastController
import eu.kanade.tachiyomi.ui.history.historyLayoutAction
import eu.kanade.tachiyomi.ui.history.showHistoryRemoved
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateSeasonSelectRoute
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

val resumeLastEpisodeSeenEvent = Channel<Unit>()

@Composable
fun animeHistoryTab(
    context: Context,
    fromMore: Boolean,
): TabContent {
    val snackbarHostState = remember { SnackbarHostState() }

    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<AnimeHistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val searchQuery = state.searchQuery ?: ""
    val cast = rememberAnimeCastController()
    val scope = rememberCoroutineScope()

    fun castEpisode(episode: Episode) {
        scope.launch {
            val anime = viewModel.getAnime(episode.animeId) ?: return@launch
            cast.send(anime, listOf(episode))
        }
    }

    suspend fun openEpisode(context: Context, episode: Episode?) {
        val playerPreferences = context.appGraph.playerPreferences
        val extPlayer = playerPreferences.alwaysUseExternalPlayer().get()
        if (episode != null) {
            MainActivity.startPlayerActivity(
                context,
                episode.animeId,
                episode.id,
                extPlayer,
            )
        } else {
            snackbarHostState.showSnackbar(context.stringResource(AYMR.strings.no_next_episode))
        }
    }

    fun playEntries(entries: List<HistoryEntry>) {
        scope.launch {
            val single = entries.singleOrNull()
            if (single != null) {
                openEpisode(context, viewModel.getEpisode(single.itemId))
            } else {
                context.startActivity(PlayerActivity.newQueueIntent(context, entries.map { it.titleId to it.itemId }))
            }
        }
    }

    fun castEntries(entries: List<HistoryEntry>, onDispatched: () -> Unit) {
        scope.launch {
            val episodes = viewModel.castEpisodes(entries)
            if (episodes.isNotEmpty()) cast.send(episodes, onDispatched = onDispatched)
        }
    }

    val navigateUp: (() -> Unit)? = if (fromMore) {
        { navigator.pop() }
    } else {
        null
    }

    return TabContent(
        titleRes = AYMR.strings.label_anime_history,
        searchEnabled = true,
        content = { contentPadding, _ ->
            HistoryScreen(
                content = state.list,
                media = HistoryMedia.Anime,
                searchQuery = searchQuery,
                snackbarHostState = snackbarHostState,
                actions = HistoryActions(
                    onClickCover = { navigator.push(AnimeRoute(it.titleId)) },
                    onClickResume = {
                        viewModel.getNextEpisodeForAnime(it.titleId, it.itemId, toCast = cast.castsTappedEpisodes)
                    },
                    onClickFavorite = { viewModel.addFavorite(it.titleId) },
                    onRemove = viewModel::removeFromHistory,
                    onRemoveTitle = viewModel::removeTitleFromHistory,
                    onMarkSeen = viewModel::markEpisodesSeen,
                    onCast = if (cast.canSendEpisodes) {
                        { viewModel.getNextEpisodeForAnime(it.titleId, it.itemId, toCast = true) }
                    } else {
                        null
                    },
                    onPlaySelected = ::playEntries,
                    onCastSelected = ::castEntries.takeIf { cast.canSendEpisodes },
                ),
                contentPadding = contentPadding,
            )
            AnimeCastDialogs(cast)

            val onDismissRequest = { viewModel.setDialog(null) }
            when (val dialog = state.dialog) {
                is AnimeHistoryViewModel.Dialog.DeleteAll -> {
                    HistoryDeleteAllDialog(
                        onDismissRequest = onDismissRequest,
                        onDelete = viewModel::removeAllHistory,
                    )
                }

                is AnimeHistoryViewModel.Dialog.DuplicateAnime -> {
                    DuplicateAnimeDialog(
                        onDismissRequest = onDismissRequest,
                        onConfirm = {
                            viewModel.addFavorite(dialog.anime)
                        },
                        onOpenAnime = { navigator.push(AnimeRoute(dialog.duplicate.id)) },
                        onMigrate = {
                            viewModel.showMigrateDialog(dialog.anime, dialog.duplicate)
                        },
                    )
                }

                is AnimeHistoryViewModel.Dialog.ChangeCategory -> {
                    ChangeCategoryDialog(
                        initialSelection = dialog.initialSelection,
                        onDismissRequest = onDismissRequest,
                        onEditCategories = { navigator.push(CategoryRoute) },
                        onConfirm = { include, _ ->
                            viewModel.moveAnimeToCategoriesAndAddToLibrary(dialog.anime, include)
                        },
                    )
                }

                is AnimeHistoryViewModel.Dialog.Migrate -> {
                    MigrateAnimeDialog(
                        oldAnime = dialog.oldAnime,
                        newAnime = dialog.newAnime,
                        screenModel = metroViewModel<MigrateAnimeDialogScreenModel>(),
                        onDismissRequest = onDismissRequest,
                        onClickTitle = { navigator.push(AnimeRoute(dialog.oldAnime.id)) },
                        onClickSeasons = {
                            navigator.push(MigrateSeasonSelectRoute(dialog.oldAnime.id, dialog.newAnime.id))
                        },
                        onPopScreen = { navigator.replace(AnimeRoute(dialog.oldAnime.id)) },
                    )
                }

                null -> {}
            }

            LaunchedEffect(state.list) {
                if (state.list != null) {
                    (context as? MainActivity)?.ready = true
                }
            }

            LaunchedEffect(Unit) {
                // AM (DISCORD) -->
                DiscordRPCService.setScreen(context, DiscordScreen.HISTORY)
                // <-- AM (DISCORD)
                var removalSnackbar: Job? = null
                viewModel.events.collect { e ->
                    when (e) {
                        AnimeHistoryViewModel.Event.InternalError ->
                            snackbarHostState.showSnackbar(context.stringResource(MR.strings.internal_error))

                        AnimeHistoryViewModel.Event.HistoryCleared ->
                            snackbarHostState.showSnackbar(context.stringResource(MR.strings.clear_history_completed))

                        is AnimeHistoryViewModel.Event.EntriesRemoved -> {
                            // Cancelling commits the previous removal and frees the host for this snackbar.
                            removalSnackbar?.cancelAndJoin()
                            removalSnackbar = launch {
                                snackbarHostState.showHistoryRemoved(
                                    message = context.stringResource(MR.strings.history_removed),
                                    undoLabel = context.stringResource(MR.strings.history_undo),
                                    onUndo = { viewModel.restoreHistory(e.historyIds) },
                                    onCommit = { viewModel.commitRemoval(e.historyIds) },
                                )
                            }
                        }

                        is AnimeHistoryViewModel.Event.OpenEpisode -> openEpisode(context, e.episode)

                        is AnimeHistoryViewModel.Event.CastEpisode -> castEpisode(e.episode)
                    }
                }
            }

            LaunchedEffect(Unit) {
                resumeLastEpisodeSeenEvent.receiveAsFlow().collectLatest {
                    val episode = viewModel.getNextEpisode()
                    if (episode != null &&
                        cast.castsTappedEpisodes
                    ) {
                        castEpisode(episode)
                    } else {
                        openEpisode(context, episode)
                    }
                }
            }
        },
        actions =
        persistentListOf(
            historyLayoutAction(),
            AppBar.Action(
                title = stringResource(MR.strings.pref_clear_history),
                icon = Icons.Outlined.DeleteSweep,
                onClick = { viewModel.setDialog(AnimeHistoryViewModel.Dialog.DeleteAll) },
            ),
        ),
        navigateUp = navigateUp,
    )
}
