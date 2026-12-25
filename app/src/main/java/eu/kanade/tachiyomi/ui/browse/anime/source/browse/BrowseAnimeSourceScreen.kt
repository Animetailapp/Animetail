package eu.kanade.tachiyomi.ui.browse.anime.source.browse

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.util.ifAnimeSourcesLoaded
import eu.kanade.presentation.browse.BrowseFilterPill
import eu.kanade.presentation.browse.RemoveEntryDialog
import eu.kanade.presentation.browse.SavedSearchCreateDialog
import eu.kanade.presentation.browse.SavedSearchDeleteDialog
import eu.kanade.presentation.browse.anime.BrowseAnimeSourceContent
import eu.kanade.presentation.browse.anime.MissingSourceScreen
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceToolbar
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.core.common.Constants
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialog
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialogScreenModel
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.BrowseAnimeSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.toImmutableList
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.AnimeSourcePreferencesRoute
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.LocalAssistUrl
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateSeasonSelectRoute
import mihon.core.navigation.WebViewRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.NewReleases
import mihon.icons.materialsymbols.roundedfilled.Favorite
import mihon.presentation.core.util.collectAsLazyPagingItems
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.source.anime.model.StubAnimeSource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleGlassTier
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.appleGlass
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.source.local.entries.anime.LocalAnimeSource

data class BrowseAnimeSearchEvent(
    val query: String,
    val genre: Boolean = false,
)

@Composable
fun BrowseAnimeSourceScreen(
    sourceId: Long,
    listingQuery: String?,
    // SY -->
    filtersJson: String? = null,
    savedSearch: Long? = null,
    // SY <--
) {
    if (!ifAnimeSourcesLoaded()) {
        LoadingScreen()
        return
    }

    val viewModel =
        assistedMetroViewModel<BrowseAnimeSourceViewModel, BrowseAnimeSourceViewModel.Factory> {
            create(
                sourceId = sourceId,
                listingQuery = listingQuery,
                filtersJson = filtersJson,
                savedSearch = savedSearch,
            )
        }
    val state by viewModel.state.collectAsState()

    val navigator = LocalNavigator.current
    val navigateUp: () -> Unit = {
        when {
            !state.isUserQuery && state.toolbarQuery != null -> viewModel.setToolbarQuery(null)
            else -> navigator.pop()
        }
    }

    // SY -->
    val context = LocalContext.current
    // SY <--

    // KMK -->
    viewModel.source.let {
        // KMK <--
        if (it is StubAnimeSource) {
            MissingSourceScreen(
                source = it,
                navigateUp = navigateUp,
            )
            return
        }
    }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    val onHelpClick = { uriHandler.openUri(LocalAnimeSource.HELP_URL) }
    val onWebViewClick = f@{
        val source = viewModel.source as? AnimeHttpSource ?: return@f
        navigator.push(
            WebViewRoute(
                url = source.getHomeUrl(),
                initialTitle = source.name,
                sourceId = source.id,
            ),
        )
    }

    var assistUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel.source) {
        assistUrl = (viewModel.source as? AnimeHttpSource)?.getHomeUrl()
    }
    LocalAssistUrl.current(assistUrl)

    var topBarHeight by remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = LocalAppleColors.current.groupedBackground,
        topBar = { scrollBehavior ->
            Column(
                modifier = Modifier
                    .onSizeChanged { topBarHeight = it.height },
            ) {
                BrowseAnimeSourceToolbar(
                    searchQuery = state.toolbarQuery,
                    onSearchQueryChange = viewModel::setToolbarQuery,
                    source = viewModel.source,
                    displayMode = viewModel.displayMode,
                    onDisplayModeChange = { viewModel.displayMode = it },
                    navigateUp = navigateUp,
                    onWebViewClick = onWebViewClick,
                    onHelpClick = onHelpClick,
                    onSettingsClick = { navigator.push(AnimeSourcePreferencesRoute(sourceId)) },
                    onSearch = viewModel::search,
                    scrollBehavior = scrollBehavior,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleGlass(
                            tier = AppleGlassTier.Bar,
                            shape = RectangleShape,
                            borderEnabled = false,
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BrowseFilterPill(
                            label = stringResource(MR.strings.popular),
                            selected = state.listing == Listing.Popular,
                            icon = MaterialSymbols.RoundedFilled.Favorite,
                            onClick = {
                                viewModel.resetFilters()
                                viewModel.setListing(Listing.Popular)
                            },
                        )
                        if (viewModel.source.supportsLatest) {
                            BrowseFilterPill(
                                label = stringResource(MR.strings.latest),
                                selected = state.listing == Listing.Latest,
                                icon = MaterialSymbols.Rounded.NewReleases,
                                onClick = {
                                    viewModel.resetFilters()
                                    viewModel.setListing(Listing.Latest)
                                },
                            )
                        }
                        // KMK -->
                        state.savedSearches.forEach { savedSearch ->
                            BrowseFilterPill(
                                label = savedSearch.name,
                                selected = state.listing is Listing.Search &&
                                    (state.listing as Listing.Search).savedSearchId == savedSearch.id,
                                onClick = {
                                    viewModel.onSavedSearch(savedSearch) {
                                        context.toast(it)
                                    }
                                },
                            )
                        }
                        // KMK <--
                        if (state.filterable) {
                            BrowseFilterPill(
                                // SY -->
                                label = if (state.filters.isNotEmpty()) {
                                    stringResource(MR.strings.action_filter)
                                } else {
                                    stringResource(MR.strings.action_search)
                                },
                                // SY <--
                                selected = state.listing is Listing.Search &&
                                    // KMK -->
                                    (state.listing as Listing.Search).savedSearchId == null,
                                // KMK <--
                                icon = MaterialSymbols.Rounded.FilterList,
                                onClick = viewModel::openFilterSheet,
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        BrowseAnimeSourceContent(
            source = viewModel.source,
            animeList = viewModel.animePagerFlowFlow.collectAsLazyPagingItems(),
            columns = viewModel.getColumnsPreference(LocalConfiguration.current.orientation),
            entries = viewModel.getColumnsPreferenceForCurrentOrientation(LocalConfiguration.current.orientation),
            topBarHeight = topBarHeight,
            displayMode = viewModel.displayMode,
            snackbarHostState = snackbarHostState,
            contentPadding = paddingValues,
            onWebViewClick = onWebViewClick,
            onHelpClick = { uriHandler.openUri(Constants.URL_HELP) },
            onLocalAnimeSourceHelpClick = onHelpClick,
            onAnimeClick = { navigator.push(AnimeRoute(it.id, true)) },
            onAnimeLongClick = { anime ->
                scope.launchIO {
                    val duplicateAnime = viewModel.getDuplicateAnimelibAnime(anime)
                    when {
                        anime.favorite -> viewModel.requestRemoval(anime)

                        duplicateAnime != null -> viewModel.setDialog(
                            BrowseAnimeSourceViewModel.Dialog.AddDuplicateAnime(
                                anime,
                                duplicateAnime,
                            ),
                        )

                        else -> viewModel.addFavorite(anime)
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
        )
    }

    val onDismissRequest = { viewModel.setDialog(null) }
    when (val dialog = state.dialog) {
        is BrowseAnimeSourceViewModel.Dialog.Filter -> {
            SourceFilterAnimeDialog(
                onDismissRequest = onDismissRequest,
                filters = state.filters,
                onReset = viewModel::resetFilters,
                onFilter = { viewModel.search(filters = state.filters) },
                onUpdate = viewModel::setFilters,
                // SY -->
                startExpanded = viewModel.startExpanded,
                onSave = viewModel::onSaveSearch,
                savedSearches = state.savedSearches,
                onSavedSearch = { search ->
                    viewModel.onSavedSearch(search) {
                        context.toast(it)
                    }
                },
                onSavedSearchPress = viewModel::onSavedSearchPress,
                // KMK -->
                onSavedSearchPressDesc = stringResource(TLMR.strings.saved_searches_delete),
                // KMK <--
                // SY <--
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.AddDuplicateAnime -> {
            DuplicateAnimeDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.changeAnimeFavorite(dialog.anime) },
                onOpenAnime = { navigator.push(AnimeRoute(dialog.duplicate.id)) },
                onMigrate = {
                    viewModel.setDialog(
                        BrowseAnimeSourceViewModel.Dialog.Migrate(dialog.anime, dialog.duplicate),
                    )
                },
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.Migrate -> {
            MigrateAnimeDialog(
                oldAnime = dialog.oldAnime,
                newAnime = dialog.newAnime,
                screenModel = metroViewModel<MigrateAnimeDialogScreenModel>(),
                onDismissRequest = onDismissRequest,
                onClickTitle = { navigator.push(AnimeRoute(dialog.oldAnime.id)) },
                onClickSeasons = {
                    navigator.push(MigrateSeasonSelectRoute(dialog.oldAnime.id, dialog.newAnime.id))
                },
                onPopScreen = navigator::pop,
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.RemoveAnime -> {
            RemoveEntryDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.changeAnimeFavorite(dialog.anime) },
                entryToRemove = dialog.anime.title,
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.ChangeAnimeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = { navigator.push(CategoryRoute) },
                onConfirm = { include, _ ->
                    viewModel.changeAnimeFavorite(dialog.anime)
                    viewModel.moveAnimeToCategories(dialog.anime, include)
                },
            )
        }

        is BrowseAnimeSourceViewModel.Dialog.CreateSavedSearch -> SavedSearchCreateDialog(
            onDismissRequest = onDismissRequest,
            currentSavedSearches = state.savedSearches.map { it.name }.toImmutableList(),
            saveSearch = viewModel::saveSearch,
        )

        is BrowseAnimeSourceViewModel.Dialog.DeleteSavedSearch -> SavedSearchDeleteDialog(
            onDismissRequest = onDismissRequest,
            name = dialog.name,
            deleteSavedSearch = { viewModel.deleteSearch(dialog.idToDelete) },
        )

        else -> {}
    }

    ResultEffect<BrowseAnimeSearchEvent> {
        if (it.genre) {
            viewModel.searchGenre(it.query)
        } else {
            viewModel.search(it.query)
        }
    }
}
