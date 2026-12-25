package eu.kanade.tachiyomi.ui.library.anime

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.components.SwipeableSnackbar
import eu.kanade.presentation.entries.anime.components.cast.CastEpisode
import eu.kanade.presentation.entries.components.LibraryBottomActionMenu
import eu.kanade.presentation.library.DeleteLibraryEntryDialog
import eu.kanade.presentation.library.DeleteRemovedDownloadsDialog
import eu.kanade.presentation.library.anime.AnimeLibraryContent
import eu.kanade.presentation.library.anime.AnimeLibrarySettingsDialog
import eu.kanade.presentation.library.components.LibraryToolbar
import eu.kanade.presentation.library.components.NothingDueSnackbarEffect
import eu.kanade.presentation.more.onboarding.GETTING_STARTED_URL
import eu.kanade.tachiyomi.data.connections.discord.DiscordRPCService
import eu.kanade.tachiyomi.data.connections.discord.DiscordScreen
import eu.kanade.tachiyomi.data.library.LibraryUpdateKind
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateJob
import eu.kanade.tachiyomi.data.sync.SyncDataJob
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs
import eu.kanade.tachiyomi.ui.entries.anime.cast.rememberAnimeCastController
import eu.kanade.tachiyomi.ui.home.ShowBottomNavEvent
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.library.requestSecretCategoryUnlock
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeMigrationConfigRoute
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.library.anime.model.AnimeLibraryGroup
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_OUTSIDE_RELEASE_PERIOD
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.source.local.entries.anime.isLocal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimeLibraryTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val resultEventBus = LocalResultEventBus.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val viewModel = metroViewModel<AnimeLibraryViewModel>()
    val settingsViewModel = metroViewModel<AnimeLibrarySettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val cast = rememberAnimeCastController()

    val libraryPreferences = context.appGraph.libraryPreferences
    val updateRestrictions by libraryPreferences.autoUpdateMangaRestrictions.collectAsState()
    val manualUpdateChecksEverything by libraryPreferences.manualUpdateIgnoresReleasePeriod.collectAsState()

    var lastUpdatedCategory by remember { mutableStateOf<Category?>(null) }

    fun startUpdate(category: Category?, checkEveryEntry: Boolean): Boolean {
        lastUpdatedCategory = category
        // SY -->
        val started = AnimeLibraryUpdateJob.startNow(
            context = context,
            category = if (state.groupType == AnimeLibraryGroup.BY_DEFAULT) category else null,
            group = state.groupType,
            groupExtra = when (state.groupType) {
                AnimeLibraryGroup.BY_DEFAULT -> null

                AnimeLibraryGroup.BY_SOURCE, AnimeLibraryGroup.BY_TRACK_STATUS,
                AnimeLibraryGroup.BY_TAG,
                -> category?.id?.toString()

                AnimeLibraryGroup.BY_STATUS -> category?.id?.minus(1)?.toString()

                else -> null
            },
            checkEveryEntry = checkEveryEntry,
        )
        // SY <--
        scope.launch {
            val msgRes = when {
                !started -> MR.strings.update_already_running
                category == null -> MR.strings.updating_library
                else -> MR.strings.updating_category
            }
            snackbarHostState.showSnackbar(context.stringResource(msgRes))
        }
        return started
    }
    val onClickRefresh: (Category?) -> Boolean = { startUpdate(it, checkEveryEntry = false) }

    NothingDueSnackbarEffect(LibraryUpdateKind.ANIME, snackbarHostState) {
        startUpdate(lastUpdatedCategory, checkEveryEntry = true)
    }

    suspend fun openEpisode(episode: Episode) {
        val playerPreferences = context.appGraph.playerPreferences
        val extPlayer = playerPreferences.alwaysUseExternalPlayer().get()
        MainActivity.startPlayerActivity(
            context,
            episode.animeId,
            episode.id,
            extPlayer,
        )
    }

    fun castSelection() {
        scope.launchIO {
            val episodes = viewModel.unseenEpisodesOfSelection().map { (anime, episode) ->
                CastEpisode(anime, episode)
            }
            withUIContext {
                if (episodes.isEmpty()) {
                    context.toast(TLMR.strings.cast_library_nothing_to_watch)
                    return@withUIContext
                }
                cast.send(episodes, toQueue = true, onDispatched = viewModel::clearSelection)
            }
        }
    }

    val defaultTitle = stringResource(AYMR.strings.label_anime_library)

    Scaffold(
        topBar = { scrollBehavior ->
            val title = state.getToolbarTitle(
                defaultTitle = defaultTitle,
                defaultCategoryTitle = stringResource(MR.strings.label_default),
                page = viewModel.activeCategoryIndex,
            )
            val tabVisible = state.showCategoryTabs && state.categories.size > 1
            LibraryToolbar(
                hasActiveFilters = state.hasActiveFilters,
                selectedCount = state.selection.size,
                title = title,
                onClickUnselectAll = viewModel::clearSelection,
                onClickSelectAll = { viewModel.selectAll(viewModel.activeCategoryIndex) },
                onClickInvertSelection = {
                    viewModel.invertSelection(
                        viewModel.activeCategoryIndex,
                    )
                },
                onClickFilter = viewModel::showSettingsDialog,
                onClickReshuffle = if (state.isRandomSortActive(viewModel.activeCategoryIndex)) {
                    viewModel::reshuffle
                } else {
                    null
                },
                categoryName = state.categories.takeIf { it.size > 1 }
                    ?.getOrNull(viewModel.activeCategoryIndex)
                    ?.visualName,
                onClickRefresh = {
                    onClickRefresh(
                        state.categories[viewModel.activeCategoryIndex],
                    )
                },
                onClickGlobalUpdate = { onClickRefresh(null) },
                // Only offered while plain updates skip the entries not predicted to release today
                onClickCheckEveryEntry = if (
                    ENTRY_OUTSIDE_RELEASE_PERIOD in updateRestrictions && !manualUpdateChecksEverything
                ) {
                    { startUpdate(null, checkEveryEntry = true) }
                } else {
                    null
                },
                onClickOpenRandomEntry = {
                    scope.launch {
                        val randomItem = viewModel.getRandomAnimelibItemForCurrentCategory()
                        if (randomItem != null) {
                            navigator.push(AnimeRoute(randomItem.libraryAnime.anime.id))
                        } else {
                            snackbarHostState.showSnackbar(
                                context.stringResource(MR.strings.information_no_entries_found),
                            )
                        }
                    }
                },
                onClickSyncNow = if (context.appGraph.syncPreferences.isSyncEnabled()) {
                    {
                        if (!SyncDataJob.isRunning(context)) {
                            SyncDataJob.startNow(context)
                        } else {
                            context.toast(TLMR.strings.sync_in_progress)
                        }
                    }
                } else {
                    null
                },
                onClickReindexDownloads = {
                    context.appGraph.animeDownloadCache.invalidateCache()
                    context.toast(MR.strings.download_cache_invalidated)
                },
                searchQuery = state.searchQuery,
                onSearchQueryChange = viewModel::search,
                scrollBehavior = scrollBehavior.takeIf { !tabVisible }, // For scroll overlay when no tab
                onSecretUnlock = {
                    scope.launch {
                        val unlocked = requestSecretCategoryUnlock(
                            context = context,
                            hasSecretCategories = viewModel::hasSecretCategories,
                            unlock = viewModel::unlockSecretCategories,
                        )
                        if (unlocked) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
            )
        },
        bottomBar = {
            LibraryBottomActionMenu(
                visible = state.selectionMode,
                onChangeCategoryClicked = viewModel::openChangeCategoryDialog,
                onMarkAsViewedClicked = { viewModel.markSeenSelection(true) },
                onMarkAsUnviewedClicked = { viewModel.markSeenSelection(false) },
                onDownloadClicked = viewModel::runDownloadActionSelection
                    .takeIf { state.selection.fastAll { !it.anime.isLocal() } },
                onDeleteClicked = viewModel::openDeleteAnimeDialog,
                onMigrateClicked = {
                    val selection = state.selection.map { it.anime.id }
                    navigator.push(AnimeMigrationConfigRoute(selection))
                },
                onClickResetInfo = viewModel::resetInfo.takeIf { state.showResetInfo },
                isManga = false,
                onCastClicked = ::castSelection.takeIf { cast.canSendEpisodes },
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(horizontal = 8.dp)) {
                SwipeableSnackbar(it)
            }
        },
    ) { contentPadding ->
        when {
            state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))

            state.searchQuery.isNullOrEmpty() && !state.hasActiveFilters && state.isLibraryEmpty -> {
                val handler = LocalUriHandler.current
                EmptyScreen(
                    stringRes = MR.strings.information_empty_library,
                    modifier = Modifier.padding(contentPadding),
                    actions = persistentListOf(
                        EmptyScreenAction(
                            stringRes = MR.strings.getting_started_guide,
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            onClick = { handler.openUri(GETTING_STARTED_URL) },
                        ),
                    ),
                )
            }

            // A new pager for the library with or without the secret categories, opened on the page the
            // view model picked for it
            else -> key(state.secretCategoriesShown) {
                AnimeLibraryContent(
                    categories = state.categories,
                    searchQuery = state.searchQuery,
                    selection = state.selection,
                    contentPadding = contentPadding,
                    currentPage = { viewModel.activeCategoryIndex },
                    hasActiveFilters = state.hasActiveFilters,
                    showPageTabs = state.showCategoryTabs || !state.searchQuery.isNullOrEmpty(),
                    onChangeCurrentPage = { viewModel.activeCategoryIndex = it },
                    onAnimeClicked = { navigator.push(AnimeRoute(it)) },
                    onContinueWatchingClicked = { it: LibraryAnime ->
                        scope.launchIO {
                            val episode = viewModel.getNextUnseenEpisode(it.anime) ?: return@launchIO
                            if (cast.castsTappedEpisodes) {
                                withUIContext { cast.send(it.anime, listOf(episode)) }
                            } else {
                                openEpisode(episode)
                            }
                        }
                        Unit
                    }.takeIf { state.showAnimeContinueButton },
                    onToggleSelection = viewModel::toggleSelection,
                    onToggleRangeSelection = {
                        viewModel.toggleRangeSelection(it)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onRefresh = onClickRefresh,
                    onGlobalSearchClicked = {
                        navigator.push(
                            GlobalAnimeSearchRoute(viewModel.state.value.searchQuery ?: ""),
                        )
                    },
                    getNumberOfAnimeForCategory = { state.getAnimeCountForCategory(it) },
                    getDisplayMode = { viewModel.getDisplayMode() },
                    getColumnsForOrientation = {
                        viewModel.getColumnsPreferenceForCurrentOrientation(
                            it,
                        )
                    },
                ) { state.getAnimelibItemsByPage(it) }
            }
        }
    }

    AnimeCastDialogs(cast)

    val onDismissRequest = viewModel::closeDialog
    when (val dialog = state.dialog) {
        is AnimeLibraryViewModel.Dialog.SettingsSheet -> run {
            val category = state.categories.getOrNull(viewModel.activeCategoryIndex)
            AnimeLibrarySettingsDialog(
                onDismissRequest = onDismissRequest,
                screenModel = settingsViewModel,
                category = category,
                // SY -->
                hasCategories = state.categories.fastAny { !it.isSystemCategory },
                // SY <--
            )
        }

        is AnimeLibraryViewModel.Dialog.ChangeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = {
                    viewModel.clearSelection()
                    navigator.push(CategoryRoute)
                },
                onConfirm = { include, exclude ->
                    viewModel.clearSelection()
                    viewModel.setAnimeCategories(dialog.anime, include, exclude)
                },
            )
        }

        is AnimeLibraryViewModel.Dialog.DeleteDownloads -> {
            DeleteRemovedDownloadsDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = { deleteDownloads ->
                    viewModel.removeAnimes(dialog.anime, deleteFromLibrary = true, deleteEpisodes = deleteDownloads)
                    viewModel.clearSelection()
                },
            )
        }

        is AnimeLibraryViewModel.Dialog.DeleteAnime -> {
            DeleteLibraryEntryDialog(
                containsLocalEntry = dialog.anime.any(Anime::isLocal),
                onDismissRequest = onDismissRequest,
                onConfirm = { deleteAnime, deleteEpisode ->
                    viewModel.removeAnimes(dialog.anime, deleteAnime, deleteEpisode)
                    viewModel.clearSelection()
                },
                isManga = false,
            )
        }

        null -> {}
    }

    BackHandler(enabled = state.selectionMode || state.searchQuery != null) {
        when {
            state.selectionMode -> viewModel.clearSelection()
            state.searchQuery != null -> viewModel.search(null)
        }
    }

    LaunchedEffect(state.selectionMode, state.dialog) {
        resultEventBus.sendResult(result = ShowBottomNavEvent(!state.selectionMode))
    }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            (context as? MainActivity)?.ready = true
            // AM (DISCORD) -->
            DiscordRPCService.setScreen(context, DiscordScreen.LIBRARY)
            // <-- AM (DISCORD)
        }
    }

    ResultEffect<AnimeLibrarySearchEvent> {
        viewModel.search(it.query)
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.AnimeLibrary.reselectEventKey) {
        viewModel.showSettingsDialog()
    }
}

data class AnimeLibrarySearchEvent(val query: String)
