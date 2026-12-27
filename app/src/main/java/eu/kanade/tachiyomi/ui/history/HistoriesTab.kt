package eu.kanade.tachiyomi.ui.history

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.history.HistoryLayout
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.pageDistance
import eu.kanade.domain.history.pagerBlend
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.currentNavigationStyle
import eu.kanade.presentation.components.MediaSegment
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.presentation.history.HistoryTopBarState
import eu.kanade.presentation.history.LocalHistoryRowSwipe
import eu.kanade.presentation.history.LocalHistoryTopBar
import eu.kanade.presentation.history.components.hero.HistoryBackdropLayer
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryViewModel
import eu.kanade.tachiyomi.ui.history.anime.animeHistoryTab
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryViewModel
import eu.kanade.tachiyomi.ui.history.manga.mangaHistoryTab
import eu.kanade.tachiyomi.ui.main.MainActivity
import kotlinx.collections.immutable.persistentListOf
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun HistoriesTab() {
    val context = LocalContext.current
    val fromMore = currentNavigationStyle() == NavStyle.MOVE_HISTORY_TO_MORE
    // Hoisted for history tab's search bar
    val mangaHistoryViewModel = metroViewModel<MangaHistoryViewModel>()
    val mangaHistoryState by mangaHistoryViewModel.state.collectAsStateWithLifecycle()
    val mangaSearchQuery = mangaHistoryState.searchQuery
    // KMK -->
    val feedScreenModel = metroViewModel<FeedScreenModel>()
    // KMK <--
    val animeHistoryViewModel = metroViewModel<AnimeHistoryViewModel>()
    val animeHistoryState by animeHistoryViewModel.state.collectAsStateWithLifecycle()
    val animeSearchQuery = animeHistoryState.searchQuery

    var rowSwiping by remember { mutableStateOf(false) }
    val onRowSwipe = remember { { swiping: Boolean -> rowSwiping = swiping } }
    val pagerState = rememberPagerState { TabMedia.size }
    val layout by remember { context.appGraph.uiPreferences.historyLayout }.collectAsState()
    val topBar = remember(pagerState) {
        HistoryTopBarState { media ->
            pageDistance(TabMedia.indexOf(media), pagerState.currentPage, pagerState.currentPageOffsetFraction)
        }
    }

    CompositionLocalProvider(
        LocalHistoryRowSwipe provides onRowSwipe,
        LocalHistoryTopBar provides topBar,
    ) {
        TabbedScreen(
            titleRes = MR.strings.label_recent_manga,
            tabs = persistentListOf(
                animeHistoryTab(context, fromMore),
                mangaHistoryTab(context, fromMore),
            ),
            state = pagerState,
            userScrollEnabled = !rowSwiping,
            mangaSearchQuery = mangaSearchQuery,
            onChangeMangaSearchQuery = mangaHistoryViewModel::updateSearchQuery,
            animeSearchQuery = animeSearchQuery,
            onChangeAnimeSearchQuery = animeHistoryViewModel::search,
            animeExtensionsTabIndex = TAB_ANIME,
            mangaExtensionsTabIndex = TAB_MANGA,
            // KMK -->
            feedScreenModel = feedScreenModel,
            // KMK <--
            topBarOpacity = { pagerState.blend { topBar.opacity(TabMedia[it]) } },
            overlayBackground = { HistoryBackdropLayer(topBar, it) },
            overlaySegments = MediaSegments,
            overlayTabsMinHeight = if (layout == HistoryLayout.Compact) 44.dp else 60.dp,
            overlayTabsDrop = { pagerState.blend { topBar.tabsDrop(TabMedia[it]) } },
            scrollPageToTop = { topBar.scrollToTop(TabMedia[it]) },
            pageScrollState = { topBar.scrollState(TabMedia[it]) },
        )
    }

    LaunchedEffect(Unit) {
        (context as? MainActivity)?.ready = true
    }
}

private fun PagerState.blend(pageValue: (page: Int) -> Float): Float =
    pagerBlend(currentPage, currentPageOffsetFraction, TabMedia.size, pageValue)

private const val TAB_ANIME = 0
private const val TAB_MANGA = 1
private val MediaSegments = listOf(
    MediaSegment(Icons.Outlined.VideoLibrary, MR.strings.label_anime),
    MediaSegment(Icons.Outlined.Book, MR.strings.label_manga),
)
private val TabMedia = listOf(HistoryMedia.Anime, HistoryMedia.Manga)
