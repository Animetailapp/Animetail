package eu.kanade.presentation.browse.anime

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.browse.GlobalSearchErrorResultItem
import eu.kanade.presentation.browse.GlobalSearchLoadingResultItem
import eu.kanade.presentation.browse.GlobalSearchResultItem
import eu.kanade.presentation.browse.anime.components.BrowseSourceFloatingActionButton
import eu.kanade.presentation.browse.components.GlobalSearchCardRow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.util.formattedMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Public
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.source.anime.model.FeedSavedSearch
import tachiyomi.domain.source.anime.model.SavedSearch
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus

sealed class SourceFeedUI {
    abstract val id: Long

    abstract val title: Any

    abstract val results: List<Anime>?

    abstract fun withResults(results: List<Anime>?): SourceFeedUI

    data class Latest(override val results: List<Anime>?) : SourceFeedUI() {
        override val id: Long = -1
        override val title: StringResource
            get() = MR.strings.latest

        override fun withResults(results: List<Anime>?): SourceFeedUI {
            return copy(results = results)
        }
    }
    data class Browse(override val results: List<Anime>?) : SourceFeedUI() {
        override val id: Long = -2
        override val title: StringResource
            get() = MR.strings.browse

        override fun withResults(results: List<Anime>?): SourceFeedUI {
            return copy(results = results)
        }
    }
    data class SourceSavedSearch(
        val feed: FeedSavedSearch,
        val savedSearch: SavedSearch,
        override val results: List<Anime>?,
    ) : SourceFeedUI() {
        override val id: Long
            get() = feed.id

        override val title: String
            get() = savedSearch.name

        override fun withResults(results: List<Anime>?): SourceFeedUI {
            return copy(results = results)
        }
    }
}

@Composable
fun SourceFeedScreen(
    name: String,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    items: ImmutableList<SourceFeedUI>,
    errors: Map<Long, Throwable>,
    hasFilters: Boolean,
    onFabClick: () -> Unit,
    onClickBrowse: () -> Unit,
    onClickLatest: () -> Unit,
    onClickSavedSearch: (SavedSearch) -> Unit,
    // KMK -->
    // onClickDelete: (FeedSavedSearch) -> Unit,
    onLongClickFeed: (SourceFeedUI.SourceSavedSearch, Boolean, Boolean) -> Unit,
    // KMK <--
    onClickManga: (Anime) -> Unit,
    onClickSearch: (String) -> Unit,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    getMangaState: @Composable (Anime) -> State<Anime>,
    // KMK -->
    navigateUp: () -> Unit,
    onWebViewClick: (() -> Unit)?,
    onSourceSettingClick: (() -> Unit?)?,
    onSortFeedClick: (() -> Unit)?,
    onLongClickManga: (Anime) -> Unit,
    // KMK <--
) {
    Scaffold(
        containerColor = LocalAppleColors.current.groupedBackground,
        topBar = { scrollBehavior ->
            // KMK -->
            // KMK <--
            SourceFeedToolbar(
                title = name,
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                scrollBehavior = scrollBehavior,
                onClickSearch = onClickSearch,
                // KMK -->
                navigateUp = navigateUp,
                onRefreshClick = onRefresh,
                onWebViewClick = onWebViewClick,
                onSourceSettingClick = onSourceSettingClick,
                onSortFeedClick = onSortFeedClick,
                // KMK <--
            )
        },
        floatingActionButton = {
            BrowseSourceFloatingActionButton(
                isVisible = hasFilters,
                onFabClick = onFabClick,
            )
        },
    ) { paddingValues ->
        Crossfade(targetState = isLoading, label = "source_feed") { state ->
            when (state) {
                true -> LoadingScreen(Modifier.padding(paddingValues))

                false -> {
                    PullRefresh(
                        refreshing = isRefreshing,
                        enabled = true,
                        onRefresh = onRefresh,
                        indicatorPadding = paddingValues,
                    ) {
                        SourceFeedList(
                            items = items,
                            errors = errors,
                            paddingValues = paddingValues,
                            getMangaState = getMangaState,
                            onClickBrowse = onClickBrowse,
                            onClickLatest = onClickLatest,
                            onClickSavedSearch = onClickSavedSearch,
                            // KMK -->
                            // onClickDelete = onClickDelete,
                            onLongClickFeed = onLongClickFeed,
                            // KMK <--
                            onClickManga = onClickManga,
                            onLongClickManga = onLongClickManga,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SourceFeedList(
    items: ImmutableList<SourceFeedUI>,
    errors: Map<Long, Throwable>,
    paddingValues: PaddingValues,
    getMangaState: @Composable ((Anime) -> State<Anime>),
    onClickBrowse: () -> Unit,
    onClickLatest: () -> Unit,
    onClickSavedSearch: (SavedSearch) -> Unit,
    // KMK -->
    // onClickDelete: (FeedSavedSearch) -> Unit,
    onLongClickFeed: (SourceFeedUI.SourceSavedSearch, Boolean, Boolean) -> Unit,
    // KMK <--
    onClickManga: (Anime) -> Unit,
    onLongClickManga: (Anime) -> Unit = {},
) {
    val savedSearches = items.filterIsInstance<SourceFeedUI.SourceSavedSearch>()
    ScrollbarLazyColumn(
        contentPadding = paddingValues + topSmallPaddingValues + PaddingValues(bottom = 16.dp),
    ) {
        // KMK -->
        itemsIndexed(
            items,
            key = { _, it -> "source-feed-${it.id}" },
        ) { _, item ->
            // KMK <--
            val savedIndex = if (item is SourceFeedUI.SourceSavedSearch) savedSearches.indexOf(item) else -1
            GlobalSearchResultItem(
                modifier = Modifier.animateItem(),
                title =
                if (item !is SourceFeedUI.SourceSavedSearch) {
                    stringResource(item.title as StringResource)
                } else {
                    // KMK <--
                    item.title
                },
                subtitle = null,
                resultCount = item.results?.size,
                onClick = when (item) {
                    is SourceFeedUI.Browse -> onClickBrowse

                    is SourceFeedUI.Latest -> onClickLatest

                    is SourceFeedUI.SourceSavedSearch -> {
                        { onClickSavedSearch(item.savedSearch) }
                    }
                },
                onLongClick = if (item is SourceFeedUI.SourceSavedSearch) {
                    { onLongClickFeed(item, savedIndex > 0, savedIndex < savedSearches.lastIndex) }
                } else {
                    null
                },
            ) {
                SourceFeedItem(
                    item = item,
                    error = errors[item.id],
                    getMangaState = { getMangaState(it) },
                    onClickManga = onClickManga,
                    onLongClickManga = onLongClickManga,
                )
            }
        }
    }
}

@Composable
fun SourceFeedItem(
    item: SourceFeedUI,
    error: Throwable?,
    getMangaState: @Composable ((Anime) -> State<Anime>),
    onClickManga: (Anime) -> Unit,
    onLongClickManga: (Anime) -> Unit = {},
) {
    val results = item.results
    when {
        results == null -> {
            GlobalSearchLoadingResultItem()
        }

        error != null -> {
            GlobalSearchErrorResultItem(message = with(LocalContext.current) { error.formattedMessage })
        }

        results.isEmpty() -> {
            GlobalSearchErrorResultItem(message = stringResource(MR.strings.no_results_found))
        }

        else -> {
            GlobalSearchCardRow(
                titles = item.results.orEmpty(),
                getAnime = getMangaState,
                onClick = onClickManga,
                onLongClick = onLongClickManga,
                // KMK <--
            )
        }
    }
}

@Composable
fun SourceFeedToolbar(
    title: String,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    onClickSearch: (String) -> Unit,
    // KMK -->
    navigateUp: () -> Unit,
    onRefreshClick: () -> Unit,
    onWebViewClick: (() -> Unit)?,
    onSourceSettingClick: (() -> Unit?)?,
    onSortFeedClick: (() -> Unit)?,
    // KMK <--
) {
    SearchToolbar(
        titleContent = { AppBarTitle(title) },
        searchQuery = searchQuery,
        onChangeSearchQuery = onSearchQueryChange,
        onSearch = onClickSearch,
        // KMK -->
        navigateUp = navigateUp,
        onClickCloseSearch = navigateUp,
        // KMK <--
        scrollBehavior = scrollBehavior,
        placeholderText = stringResource(MR.strings.action_search_hint),
        // KMK -->
        actions = {
            AppBarActions(
                actions = persistentListOf<AppBar.AppBarAction>().builder()
                    .apply {
                        onWebViewClick?.let {
                            add(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_web_view),
                                    onClick = { onWebViewClick() },
                                    icon = MaterialSymbols.Rounded.Public,
                                ),
                            )
                        }

                        add(
                            AppBar.OverflowAction(
                                title = stringResource(MR.strings.action_webview_refresh),
                                onClick = onRefreshClick,
                            ),
                        )

                        onSortFeedClick?.let {
                            add(
                                AppBar.OverflowAction(
                                    title = stringResource(TLMR.strings.action_sort_feed),
                                    onClick = { onSortFeedClick() },
                                ),
                            )
                        }

                        onSourceSettingClick?.let {
                            add(
                                AppBar.OverflowAction(
                                    title = stringResource(MR.strings.label_settings),
                                    onClick = { onSourceSettingClick() },
                                ),
                            )
                        }
                    }
                    .build(),
            )
        },
        // KMK <--
    )
}
