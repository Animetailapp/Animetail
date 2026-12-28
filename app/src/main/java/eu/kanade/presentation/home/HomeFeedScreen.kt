package eu.kanade.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.result.LocalResultEventBus
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import eu.kanade.tachiyomi.ui.home.HomeTab
import eu.kanade.tachiyomi.ui.home.TabEvent
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.LocalAppleHazeState
import tachiyomi.presentation.core.apple.appleHazeSource
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen

/**
 * Full Home Feed screen connected to real database & tracker data, styled with floating glass chrome
 * and edge-to-edge hero storytelling.
 */
@Composable
fun HomeFeedScreen(
    screenModel: HomeFeedScreenModel = metroViewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val appleColors = LocalAppleColors.current
    val density = LocalDensity.current
    val tabletUi = isTabletUi()

    val state by screenModel.state.collectAsState()
    var selectedMediaType by rememberSaveable { mutableStateOf(MediaType.ALL) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        HomeTab.openSettingsSheetEvent.receiveAsFlow().collectLatest {
            showSettingsDialog = true
        }
    }

    val onItemClick: (HomeItemData) -> Unit = { item ->
        if (item.inLibrary) {
            if (item.isAnime) {
                navigator.push(AnimeRoute(item.id))
            } else {
                navigator.push(MangaRoute(item.id))
            }
        } else {
            if (item.isAnime) {
                navigator.push(GlobalAnimeSearchRoute(item.title))
            } else {
                navigator.push(GlobalMangaSearchRoute(item.title))
            }
        }
    }

    // Direct player/reader action for Continue Watching / Reading
    val onContinueItemClick: (HomeItemData) -> Unit = { item ->
        if (item.isAnime && item.episodeId != null) {
            scope.launch {
                val useExternal = context.appGraph.playerPreferences.alwaysUseExternalPlayer().get()
                MainActivity.startPlayerActivity(context, item.id, item.episodeId, useExternal)
            }
        } else if (!item.isAnime && item.chapterId != null) {
            context.startActivity(ReaderActivity.newIntent(context, item.id, item.chapterId))
        } else {
            onItemClick(item)
        }
    }

    if (showSettingsDialog) {
        HomeFeedSettingsDialog(
            state = state,
            onToggleSection = { screenModel.toggleSection(it) },
            onSetMediaFilter = { screenModel.setMediaFilter(it) },
            onToggleAutoScrollHero = { screenModel.toggleAutoScrollHero() },
            onSetHeroSource = { screenModel.setHeroSource(it) },
            onSetItemsPerSection = { screenModel.setItemsPerSection(it) },
            onToggleHideCompleted = { screenModel.toggleHideCompletedInRecommended() },
            onToggleEnableTmdb = { screenModel.toggleEnableTmdb() },
            onToggleEnableAnilist = { screenModel.toggleEnableAnilist() },
            onDismissRequest = { showSettingsDialog = false },
        )
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = if (tabletUi) {
        navBarBottom + 24.dp
    } else {
        navBarBottom + 96.dp
    }

    val feedHazeState = LocalAppleHazeState.current
    val listState = rememberLazyListState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }

    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    val filteredHeroList = remember(state.heroList, selectedMediaType) {
        state.heroList.filterByMediaType(selectedMediaType)
    }
    val filteredContinue = remember(state.continueList, selectedMediaType) {
        state.continueList.filterByMediaType(selectedMediaType)
    }
    val filteredBecauseYouWatched = remember(state.becauseYouWatchedList, selectedMediaType, state.itemsPerSection) {
        state.becauseYouWatchedList.filterByMediaType(selectedMediaType).take(state.itemsPerSection)
    }
    val filteredRecommended = remember(state.recommendedList, selectedMediaType, state.itemsPerSection) {
        state.recommendedList.filterByMediaType(selectedMediaType).take(state.itemsPerSection)
    }
    val filteredMovies = remember(state.movieList, selectedMediaType, state.itemsPerSection) {
        state.movieList.filterByMediaType(selectedMediaType).take(state.itemsPerSection)
    }
    val filteredSeries = remember(state.seriesList, selectedMediaType, state.itemsPerSection) {
        state.seriesList.filterByMediaType(selectedMediaType).take(state.itemsPerSection)
    }
    val filteredAnime = remember(state.animeList, selectedMediaType, state.itemsPerSection) {
        state.animeList.filterByMediaType(selectedMediaType).take(state.itemsPerSection)
    }
    val filteredManga = remember(state.mangaList, selectedMediaType, state.itemsPerSection) {
        state.mangaList.filterByMediaType(selectedMediaType).take(state.itemsPerSection)
    }

    val hasHero = state.showFeatured && filteredHeroList.isNotEmpty()
    val hasAnySection =
        (state.showContinue && filteredContinue.isNotEmpty()) ||
            (
                state.showBecauseYouWatched && state.becauseYouWatchedTitle != null &&
                    filteredBecauseYouWatched.isNotEmpty()
                ) ||
            (state.showRecommended && filteredRecommended.isNotEmpty()) ||
            (state.showPopularMovies && filteredMovies.isNotEmpty()) ||
            (state.showPopularSeries && filteredSeries.isNotEmpty()) ||
            (state.showPopularAnime && filteredAnime.isNotEmpty()) ||
            (state.showPopularManga && filteredManga.isNotEmpty())

    Scaffold(
        containerColor = appleColors.groupedBackground,
        contentWindowInsets = WindowInsets(0),
        registerHazeSource = false,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            PullRefresh(
                refreshing = state.isRefreshing,
                onRefresh = { screenModel.refresh() },
                enabled = true,
                indicatorPadding = PaddingValues(top = headerHeightDp),
                modifier = Modifier
                    .fillMaxSize()
                    .appleHazeSource(state = feedHazeState),
            ) {
                if (state.isLoading) {
                    LoadingScreen(
                        modifier = modifier
                            .fillMaxSize()
                            .padding(top = headerHeightDp, bottom = bottomClearance),
                    )
                } else if (!hasHero && !hasAnySection) {
                    val emptyActions = buildList {
                        if (selectedMediaType != MediaType.ALL) {
                            add(
                                EmptyScreenAction(
                                    stringRes = MR.strings.label_all_media,
                                    icon = Icons.Outlined.Close,
                                    onClick = { selectedMediaType = MediaType.ALL },
                                ),
                            )
                        }
                        add(
                            EmptyScreenAction(
                                stringRes = MR.strings.action_retry,
                                icon = Icons.Outlined.Refresh,
                                onClick = { screenModel.refresh() },
                            ),
                        )
                    }
                    EmptyScreen(
                        stringRes = MR.strings.information_no_entries_found,
                        modifier = modifier
                            .fillMaxSize()
                            .padding(top = headerHeightDp, bottom = bottomClearance),
                        actions = emptyActions,
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomClearance),
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                    ) {
                        // 1. Edge-to-edge Cinematic Hero Carousel (or top spacer when hidden/empty)
                        if (hasHero) {
                            item(key = "hero_carousel") {
                                HeroMediaCarousel(
                                    heroList = filteredHeroList,
                                    onItemClick = onContinueItemClick,
                                    onLibraryClick = onItemClick,
                                    autoScrollHero = state.autoScrollHero,
                                    topClearance = headerHeightDp,
                                )
                            }
                        } else {
                            item(key = "top_header_clearance") {
                                Spacer(modifier = Modifier.height(headerHeightDp + 4.dp))
                            }
                        }

                        // 2. Continue Watching & Reading
                        if (state.showContinue && filteredContinue.isNotEmpty()) {
                            item(key = "continue_section") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SectionHeader(title = stringResource(MR.strings.label_continue_watching_reading))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        itemsIndexed(
                                            items = filteredContinue,
                                            key = { index, item ->
                                                "continue_${index}_${item.mediaType.name}_${item.id}"
                                            },
                                        ) { _, item ->
                                            ContinueWatchingReadingCard(
                                                title = item.title,
                                                subtitle = item.subtitle,
                                                coverUrl = item.coverUrl,
                                                coverData = item.coverData,
                                                mediaType = item.mediaType,
                                                progress = item.progress,
                                                remainingInfo = item.remainingInfo,
                                                onClick = { onContinueItemClick(item) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Smart "Because you watched / read [Title]..."
                        if (state.showBecauseYouWatched &&
                            state.becauseYouWatchedTitle != null &&
                            filteredBecauseYouWatched.isNotEmpty()
                        ) {
                            item(key = "because_you_watched_section") {
                                val headerText = if (state.becauseYouWatchedIsAnime) {
                                    stringResource(MR.strings.because_you_watched, state.becauseYouWatchedTitle!!)
                                } else {
                                    stringResource(MR.strings.because_you_read, state.becauseYouWatchedTitle!!)
                                }
                                HomeFeedSection(
                                    title = headerText,
                                    items = filteredBecauseYouWatched,
                                    selectedMediaType = selectedMediaType,
                                    itemsPerSection = state.itemsPerSection,
                                    shouldFilterByType = false,
                                    onItemClick = onItemClick,
                                )
                            }
                        }

                        // 4. Recommended for you
                        if (state.showRecommended && filteredRecommended.isNotEmpty()) {
                            item(key = "recommended_section") {
                                HomeFeedSection(
                                    title = stringResource(MR.strings.label_recommended_for_you),
                                    items = filteredRecommended,
                                    selectedMediaType = selectedMediaType,
                                    itemsPerSection = state.itemsPerSection,
                                    shouldFilterByType = false,
                                    onItemClick = onItemClick,
                                )
                            }
                        }

                        // 5. Popular Movies (TMDB)
                        if (state.showPopularMovies && filteredMovies.isNotEmpty()) {
                            item(key = "popular_movies_section") {
                                HomeFeedSection(
                                    title = stringResource(MR.strings.label_popular_movies),
                                    items = filteredMovies,
                                    selectedMediaType = selectedMediaType,
                                    itemsPerSection = state.itemsPerSection,
                                    shouldFilterByType = false,
                                    onItemClick = onItemClick,
                                )
                            }
                        }

                        // 6. Popular Series (TMDB)
                        if (state.showPopularSeries && filteredSeries.isNotEmpty()) {
                            item(key = "popular_series_section") {
                                HomeFeedSection(
                                    title = stringResource(MR.strings.label_popular_series),
                                    items = filteredSeries,
                                    selectedMediaType = selectedMediaType,
                                    itemsPerSection = state.itemsPerSection,
                                    shouldFilterByType = false,
                                    onItemClick = onItemClick,
                                )
                            }
                        }

                        // 7. Popular Anime
                        if (state.showPopularAnime && filteredAnime.isNotEmpty()) {
                            item(key = "popular_anime_section") {
                                HomeFeedSection(
                                    title = stringResource(MR.strings.label_popular_anime),
                                    items = filteredAnime,
                                    selectedMediaType = selectedMediaType,
                                    itemsPerSection = state.itemsPerSection,
                                    shouldFilterByType = false,
                                    onItemClick = onItemClick,
                                )
                            }
                        }

                        // 8. Popular Manga
                        if (state.showPopularManga && filteredManga.isNotEmpty()) {
                            item(key = "popular_manga_section") {
                                HomeFeedSection(
                                    title = stringResource(MR.strings.label_popular_manga),
                                    items = filteredManga,
                                    selectedMediaType = selectedMediaType,
                                    itemsPerSection = state.itemsPerSection,
                                    shouldFilterByType = false,
                                    onItemClick = onItemClick,
                                )
                            }
                        }
                    }
                }
            }

            // Floating transparent/glass top area over hero & scrollable feed
            HomeFloatingTopHeader(
                selectedMediaType = selectedMediaType,
                onMediaTypeSelected = { selectedMediaType = it },
                onSearchClick = { resultEventBus.sendResult(result = TabEvent.Browse()) },
                onUpdatesClick = { resultEventBus.sendResult(result = TabEvent.Updates) },
                onSettingsClick = { showSettingsDialog = true },
                isScrolled = isScrolled,
                hasHero = hasHero,
                hazeState = feedHazeState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { headerHeightPx = it.height },
            )
        }
    }
}

private fun List<HomeItemData>.filterByMediaType(mediaType: MediaType): List<HomeItemData> {
    return if (mediaType == MediaType.ALL) {
        this
    } else {
        filter { it.mediaType == mediaType }
    }
}
