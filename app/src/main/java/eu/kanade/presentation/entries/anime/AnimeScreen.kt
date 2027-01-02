package eu.kanade.presentation.entries.anime

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastMap
import aniyomi.domain.anime.SeasonAnime
import aniyomi.domain.anime.SeasonDisplayMode
import eu.kanade.domain.entries.anime.model.episodesFiltered
import eu.kanade.domain.entries.anime.model.seasonsFiltered
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.anime.RelatedAnimeTitle
import eu.kanade.presentation.components.relativeDateTimeText
import eu.kanade.presentation.entries.DownloadAction
import eu.kanade.presentation.entries.EntryScreenItem
import eu.kanade.presentation.entries.anime.components.AnimeActionRow
import eu.kanade.presentation.entries.anime.components.AnimeEpisodeListItem
import eu.kanade.presentation.entries.anime.components.AnimeInfoBox
import eu.kanade.presentation.entries.anime.components.AnimeSeasonListItem
import eu.kanade.presentation.entries.anime.components.CastRow
import eu.kanade.presentation.entries.anime.components.EpisodeDownloadAction
import eu.kanade.presentation.entries.anime.components.ExpandableAnimeDescription
import eu.kanade.presentation.entries.anime.components.NextEpisodeAiringListItem
import eu.kanade.presentation.entries.anime.components.OutlinedButtonWithArrow
import eu.kanade.presentation.entries.anime.components.RelatedAnimesRow
import eu.kanade.presentation.entries.components.EntryBottomActionMenu
import eu.kanade.presentation.entries.components.EntryToolbar
import eu.kanade.presentation.entries.components.ItemHeader
import eu.kanade.presentation.entries.components.MissingItemCountListItem
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.ConfigurableAnimeSource
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadProvider
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.anime.model.EpisodeDownloadProgress
import eu.kanade.tachiyomi.source.anime.getNameForAnimeInfo
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.SourceHosterPriorityDialog
import eu.kanade.tachiyomi.ui.entries.anime.AnimeSeasonItem
import eu.kanade.tachiyomi.ui.entries.anime.AnimeViewModel
import eu.kanade.tachiyomi.ui.entries.anime.EpisodeList
import eu.kanade.tachiyomi.util.system.copyToClipboard
import kotlinx.coroutines.delay
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeSourcePreferencesRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.service.missingEntriesCount
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.anime.model.StubAnimeSource
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.FastScrollLazyVerticalGrid
import tachiyomi.presentation.core.components.TwoPanelBox
import tachiyomi.presentation.core.components.material.ExtendedFloatingActionButton
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.shouldExpandFAB
import tachiyomi.source.local.entries.anime.isLocal
import java.util.concurrent.TimeUnit
import kotlin.time.Instant

@Composable
@Suppress("ParameterNaming", "LongMethod")
fun AnimeScreen(
    state: AnimeViewModel.State.Success,
    snackbarHostState: SnackbarHostState,
    nextUpdate: Instant?,
    isTabletUi: Boolean,
    episodeSwipeStartAction: LibraryPreferences.EpisodeSwipeAction,
    episodeSwipeEndAction: LibraryPreferences.EpisodeSwipeAction,
    showNextEpisodeAirTime: Boolean,
    alwaysUseExternalPlayer: Boolean,
    // AM (FILE_SIZE) -->
    showFileSize: Boolean,
    // <-- AM (FILE_SIZE)
    navigateUp: () -> Unit,
    onEpisodeClicked: (episode: Episode, alt: Boolean) -> Unit,
    onDownloadEpisode: ((List<EpisodeList.Item>, EpisodeDownloadAction) -> Unit)?,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: (() -> Unit)?,

    // For tags menu
    onTagSearch: (String) -> Unit,

    onFilterButtonClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueWatching: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For cover dialog
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onEditFetchIntervalClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,
    // SY -->
    onEditInfoClicked: () -> Unit,
    // SY <--
    changeAnimeSkipIntro: (() -> Unit)?,
    changeAnimeAudioLanguage: (() -> Unit)?,
    changeAnimeAutoDownload: (() -> Unit)?,
    onDetectOpeningsEndingsClicked: (() -> Unit)?,
    onFallbackSourcesClicked: (() -> Unit)?,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Episode>, bookmarked: Boolean) -> Unit,
    onMultiFillermarkClicked: (List<Episode>, fillermarked: Boolean) -> Unit,
    onMultiMarkAsSeenClicked: (List<Episode>, markAsSeen: Boolean) -> Unit,
    onMarkPreviousAsSeenClicked: (Episode) -> Unit,
    onMultiDeleteClicked: (List<Episode>) -> Unit,
    onSetDateClicked: (List<Episode>) -> Unit,
    onMultiCastClicked: ((List<Episode>) -> Unit)?,
    castConnected: Boolean,
    onCastClicked: (() -> Unit)?,
    castMiniPlayer: (@Composable () -> Unit)?,

    // For episode swipe
    onEpisodeSwipe: (EpisodeList.Item, LibraryPreferences.EpisodeSwipeAction) -> Unit,

    // Episode selection
    onEpisodeSelected: (EpisodeList.Item, Boolean, Boolean, Boolean) -> Unit,
    onAllEpisodeSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,

    // Season clicked
    onSeasonClicked: (SeasonAnime) -> Unit,
    onContinueWatchingClicked: ((SeasonAnime) -> Unit)?,
    // Related anime clicked
    onRelatedAnimeClicked: (Anime) -> Unit,
    onRelatedAnimeLongClicked: (Anime) -> Unit,
    relatedAnimeDisplayMode: LibraryDisplayMode,
    // KMK -->
    getAnimeState: @Composable (Anime) -> State<Anime>,
    onRelatedAnimesScreenClick: () -> Unit,
    onRelatedAnimeClick: (Anime) -> Unit,
    onRelatedAnimeLongClick: (Anime) -> Unit,
    // KMK <--
    downloadProgressProvider: (Long) -> EpisodeDownloadProgress = { EpisodeDownloadProgress() },
) {
    val context = LocalContext.current
    val onCopyTagToClipboard: (tag: String) -> Unit = {
        if (it.isNotEmpty()) {
            context.copyToClipboard(it, it)
        }
    }

    val navigator = LocalNavigator.current
    val onSettingsClicked: (() -> Unit)? = {
        navigator.push(AnimeSourcePreferencesRoute(state.source.id, state.anime.id))
    }.takeIf { state.source is ConfigurableAnimeSource }

    var showHosterPriority by rememberSaveable(state.source.id) { mutableStateOf(false) }
    if (showHosterPriority) {
        SourceHosterPriorityDialog(state.source.id, onDismissRequest = { showHosterPriority = false })
    }
    val onHosterPriorityClicked = if (state.source is AnimeHttpSource) {
        { showHosterPriority = true }
    } else {
        null
    }

    if (!isTabletUi) {
        AnimeScreenSmallImpl(
            state = state,
            snackbarHostState = snackbarHostState,
            nextUpdate = nextUpdate,
            episodeSwipeStartAction = episodeSwipeStartAction,
            episodeSwipeEndAction = episodeSwipeEndAction,
            showNextEpisodeAirTime = showNextEpisodeAirTime,
            alwaysUseExternalPlayer = alwaysUseExternalPlayer,
            // AM (FILE_SIZE) -->
            showFileSize = showFileSize,
            // <-- AM (FILE_SIZE)
            navigateUp = navigateUp,
            onEpisodeClicked = onEpisodeClicked,
            onDownloadEpisode = onDownloadEpisode,
            downloadProgressProvider = downloadProgressProvider,
            onAddToLibraryClicked = onAddToLibraryClicked,
            onWebViewClicked = onWebViewClicked,
            onWebViewLongClicked = onWebViewLongClicked,
            onTrackingClicked = onTrackingClicked,
            onTagSearch = onTagSearch,
            onCopyTagToClipboard = onCopyTagToClipboard,
            onFilterClicked = onFilterButtonClicked,
            onRefresh = onRefresh,
            onContinueWatching = onContinueWatching,
            onSearch = onSearch,
            onCoverClicked = onCoverClicked,
            onShareClicked = onShareClicked,
            onDownloadActionClicked = onDownloadActionClicked,
            onEditCategoryClicked = onEditCategoryClicked,
            onEditIntervalClicked = onEditFetchIntervalClicked,
            onMigrateClicked = onMigrateClicked,
            onEditNotesClicked = onEditNotesClicked,
            // SY -->
            onEditInfoClicked = onEditInfoClicked,
            // SY <--
            changeAnimeSkipIntro = changeAnimeSkipIntro,
            changeAnimeAudioLanguage = changeAnimeAudioLanguage,
            changeAnimeAutoDownload = changeAnimeAutoDownload,
            onDetectOpeningsEndingsClicked = onDetectOpeningsEndingsClicked,
            onFallbackSourcesClicked = onFallbackSourcesClicked,
            onMultiBookmarkClicked = onMultiBookmarkClicked,
            onMultiFillermarkClicked = onMultiFillermarkClicked,
            onMultiMarkAsSeenClicked = onMultiMarkAsSeenClicked,
            onMarkPreviousAsSeenClicked = onMarkPreviousAsSeenClicked,
            onMultiDeleteClicked = onMultiDeleteClicked,
            onSetDateClicked = onSetDateClicked,
            onMultiCastClicked = onMultiCastClicked,
            castConnected = castConnected,
            onCastClicked = onCastClicked,
            castMiniPlayer = castMiniPlayer,
            onEpisodeSwipe = onEpisodeSwipe,
            onEpisodeSelected = onEpisodeSelected,
            onAllEpisodeSelected = onAllEpisodeSelected,
            onInvertSelection = onInvertSelection,
            onSettingsClicked = onSettingsClicked,
            onHosterPriorityClicked = onHosterPriorityClicked,
            onSeasonClicked = onSeasonClicked,
            onClickContinueWatching = onContinueWatchingClicked,
            onRelatedAnimeClicked = onRelatedAnimeClicked,
            onRelatedAnimeLongClicked = onRelatedAnimeLongClicked,
            relatedAnimeDisplayMode = relatedAnimeDisplayMode,
            // KMK -->
            getAnimeState = getAnimeState,
            onRelatedAnimesScreenClick = onRelatedAnimesScreenClick,
            onRelatedAnimeClick = onRelatedAnimeClick,
            onRelatedAnimeLongClick = onRelatedAnimeLongClick,
            // KMK <--
        )
    } else {
        AnimeScreenLargeImpl(
            state = state,
            snackbarHostState = snackbarHostState,
            nextUpdate = nextUpdate,
            episodeSwipeStartAction = episodeSwipeStartAction,
            episodeSwipeEndAction = episodeSwipeEndAction,
            showNextEpisodeAirTime = showNextEpisodeAirTime,
            alwaysUseExternalPlayer = alwaysUseExternalPlayer,
            // AM (FILE_SIZE) -->
            showFileSize = showFileSize,
            // <-- AM (FILE_SIZE)
            navigateUp = navigateUp,
            onEpisodeClicked = onEpisodeClicked,
            onDownloadEpisode = onDownloadEpisode,
            downloadProgressProvider = downloadProgressProvider,
            onAddToLibraryClicked = onAddToLibraryClicked,
            onWebViewClicked = onWebViewClicked,
            onWebViewLongClicked = onWebViewLongClicked,
            onTrackingClicked = onTrackingClicked,
            onTagSearch = onTagSearch,
            onCopyTagToClipboard = onCopyTagToClipboard,
            onFilterButtonClicked = onFilterButtonClicked,
            onRefresh = onRefresh,
            onContinueWatching = onContinueWatching,
            onSearch = onSearch,
            onCoverClicked = onCoverClicked,
            onShareClicked = onShareClicked,
            onDownloadActionClicked = onDownloadActionClicked,
            onEditCategoryClicked = onEditCategoryClicked,
            onEditIntervalClicked = onEditFetchIntervalClicked,
            changeAnimeSkipIntro = changeAnimeSkipIntro,
            changeAnimeAudioLanguage = changeAnimeAudioLanguage,
            changeAnimeAutoDownload = changeAnimeAutoDownload,
            onDetectOpeningsEndingsClicked = onDetectOpeningsEndingsClicked,
            onFallbackSourcesClicked = onFallbackSourcesClicked,
            onMigrateClicked = onMigrateClicked,
            onEditNotesClicked = onEditNotesClicked,
            // SY -->
            onEditInfoClicked = onEditInfoClicked,
            // SY <--
            onMultiBookmarkClicked = onMultiBookmarkClicked,
            onMultiFillermarkClicked = onMultiFillermarkClicked,
            onMultiMarkAsSeenClicked = onMultiMarkAsSeenClicked,
            onMarkPreviousAsSeenClicked = onMarkPreviousAsSeenClicked,
            onMultiDeleteClicked = onMultiDeleteClicked,
            onSetDateClicked = onSetDateClicked,
            onMultiCastClicked = onMultiCastClicked,
            castConnected = castConnected,
            onCastClicked = onCastClicked,
            castMiniPlayer = castMiniPlayer,
            onEpisodeSwipe = onEpisodeSwipe,
            onEpisodeSelected = onEpisodeSelected,
            onAllEpisodeSelected = onAllEpisodeSelected,
            onInvertSelection = onInvertSelection,
            onSettingsClicked = onSettingsClicked,
            onHosterPriorityClicked = onHosterPriorityClicked,
            onSeasonClicked = onSeasonClicked,
            onClickContinueWatching = onContinueWatchingClicked,
            onRelatedAnimeClicked = onRelatedAnimeClicked,
            onRelatedAnimeLongClicked = onRelatedAnimeLongClicked,
            relatedAnimeDisplayMode = relatedAnimeDisplayMode,
            // KMK -->
            getAnimeState = getAnimeState,
            onRelatedAnimesScreenClick = onRelatedAnimesScreenClick,
            onRelatedAnimeClick = onRelatedAnimeClick,
            onRelatedAnimeLongClick = onRelatedAnimeLongClick,
            // KMK <--
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ParameterNaming", "LongMethod")
private fun AnimeScreenSmallImpl(
    state: AnimeViewModel.State.Success,
    snackbarHostState: SnackbarHostState,
    nextUpdate: Instant?,
    episodeSwipeStartAction: LibraryPreferences.EpisodeSwipeAction,
    episodeSwipeEndAction: LibraryPreferences.EpisodeSwipeAction,
    showNextEpisodeAirTime: Boolean,
    alwaysUseExternalPlayer: Boolean,
    // AM (FILE_SIZE) -->
    showFileSize: Boolean,
    // <-- AM (FILE_SIZE)
    navigateUp: () -> Unit,
    onEpisodeClicked: (Episode, Boolean) -> Unit,
    onDownloadEpisode: ((List<EpisodeList.Item>, EpisodeDownloadAction) -> Unit)?,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: (() -> Unit)?,

    // For tags menu
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,

    onFilterClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueWatching: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For cover dialog
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onEditIntervalClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,
    // SY -->
    onEditInfoClicked: () -> Unit,
    // SY <--
    changeAnimeSkipIntro: (() -> Unit)?,
    changeAnimeAudioLanguage: (() -> Unit)?,
    changeAnimeAutoDownload: (() -> Unit)?,
    onDetectOpeningsEndingsClicked: (() -> Unit)?,
    onFallbackSourcesClicked: (() -> Unit)?,
    onSettingsClicked: (() -> Unit)?,
    onHosterPriorityClicked: (() -> Unit)?,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Episode>, bookmarked: Boolean) -> Unit,
    onMultiFillermarkClicked: (List<Episode>, fillermarked: Boolean) -> Unit,
    onMultiMarkAsSeenClicked: (List<Episode>, markAsSeen: Boolean) -> Unit,
    onMarkPreviousAsSeenClicked: (Episode) -> Unit,
    onMultiDeleteClicked: (List<Episode>) -> Unit,
    onSetDateClicked: (List<Episode>) -> Unit,
    onMultiCastClicked: ((List<Episode>) -> Unit)?,
    castConnected: Boolean,
    onCastClicked: (() -> Unit)?,
    castMiniPlayer: (@Composable () -> Unit)?,

    // For episode swipe
    onEpisodeSwipe: (EpisodeList.Item, LibraryPreferences.EpisodeSwipeAction) -> Unit,

    // Episode selection
    onEpisodeSelected: (EpisodeList.Item, Boolean, Boolean, Boolean) -> Unit,
    onAllEpisodeSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,

    // Season clicked
    onSeasonClicked: (SeasonAnime) -> Unit,
    onClickContinueWatching: ((SeasonAnime) -> Unit)?,
    // Related anime clicked
    onRelatedAnimeClicked: (Anime) -> Unit,
    onRelatedAnimeLongClicked: (Anime) -> Unit,
    relatedAnimeDisplayMode: LibraryDisplayMode,
    // KMK -->
    getAnimeState: @Composable ((Anime) -> State<Anime>),
    onRelatedAnimesScreenClick: () -> Unit,
    onRelatedAnimeClick: (Anime) -> Unit,
    onRelatedAnimeLongClick: (Anime) -> Unit,
    // KMK <--
    downloadProgressProvider: (Long) -> EpisodeDownloadProgress = { EpisodeDownloadProgress() },
) {
    val density = LocalDensity.current
    val offsetGridPaddingPx = with(density) { GRID_PADDING.roundToPx() }
    val gridSize = remember(state.anime) { state.anime.seasonDisplayGridSize }

    val itemListState = rememberLazyGridState()

    val seasons = remember(state) { state.processedSeasons }
    val episodes = remember(state) { state.processedEpisodes }
    val listItem = remember(state) { state.episodeListItems }
    val hasFilters = remember(state) {
        when (state.anime.fetchType) {
            FetchType.Seasons -> state.anime.seasonsFiltered(state.downloadedOnly)
            FetchType.Episodes -> state.anime.episodesFiltered(state.downloadedOnly)
        }
    }

    var toolbarHeight by remember { mutableIntStateOf(0) }

    val isAnySelected by remember {
        derivedStateOf {
            episodes.fastAny { it.selected }
        }
    }

    BackHandler(onBack = {
        if (isAnySelected) {
            onAllEpisodeSelected(false)
        } else {
            navigateUp()
        }
    })

    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val sourcePreferences = remember { context.appGraph.sourcePreferences }
    val libraryPreferences = remember { context.appGraph.libraryPreferences }
    val relatedAnimesEnabled by sourcePreferences.relatedAnimes.collectAsState()
    val expandRelatedAnimes by uiPreferences.expandRelatedAnimes.collectAsState()
    val showRelatedAnimesInOverflow by uiPreferences.relatedAnimesInOverflow.collectAsState()
    val showEpisodeTimestamps by uiPreferences.showEpisodeTimestamps.collectAsState()
    val hideMissingChapters by libraryPreferences.hideMissingChapters.collectAsState()
    val showCast by uiPreferences.showCast.collectAsState()

    BoxWithConstraints {
        val density = LocalDensity.current
        val containerHeightPx = with(density) { this@BoxWithConstraints.maxHeight.roundToPx() }
        Scaffold(
            topBar = {
                val selectedEpisodeCount: Int = remember(episodes) {
                    episodes.count { it.selected }
                }
                val isFirstItemVisible by remember {
                    derivedStateOf { itemListState.firstVisibleItemIndex == 0 }
                }
                val isFirstItemScrolled by remember {
                    derivedStateOf { itemListState.firstVisibleItemScrollOffset > 0 }
                }
                val titleAlpha by animateFloatAsState(
                    if (!isFirstItemVisible) 1f else 0f,
                    label = "Top Bar Title",
                )
                val backgroundAlpha by animateFloatAsState(
                    if (!isFirstItemVisible || isFirstItemScrolled) 1f else 0f,
                    label = "Top Bar Background",
                )
                EntryToolbar(
                    title = state.anime.title,
                    hasFilters = hasFilters,
                    navigateUp = navigateUp,
                    onClickFilter = onFilterClicked,
                    onClickShare = onShareClicked,
                    onClickDownload = onDownloadActionClicked,
                    castConnected = castConnected,
                    onClickCast = onCastClicked,
                    onClickEditCategory = onEditCategoryClicked,
                    onClickRefresh = onRefresh,
                    onClickMigrate = onMigrateClicked,
                    onClickEditNotes = onEditNotesClicked,
                    // SY -->
                    onClickEditInfo = onEditInfoClicked.takeIf { state.anime.favorite },
                    // SY <--
                    // KMK -->
                    onClickRelatedAnimes = onRelatedAnimesScreenClick.takeIf {
                        !expandRelatedAnimes &&
                            showRelatedAnimesInOverflow
                    },
                    // KMK <--
                    onClickSettings = onSettingsClicked,
                    onClickHosterPriority = onHosterPriorityClicked,
                    changeAnimeSkipIntro = changeAnimeSkipIntro,
                    changeAnimeAudioLanguage = changeAnimeAudioLanguage,
                    changeAnimeAutoDownload = changeAnimeAutoDownload,
                    onClickDetectOpeningsEndings = onDetectOpeningsEndingsClicked,
                    onClickFallbackSources = onFallbackSourcesClicked,
                    actionModeCounter = selectedEpisodeCount,
                    onCancelActionMode = { onAllEpisodeSelected(false) },
                    onSelectAll = { onAllEpisodeSelected(true) },
                    onInvertSelection = { onInvertSelection() },
                    titleAlphaProvider = { titleAlpha },
                    backgroundAlphaProvider = { backgroundAlpha },
                    isManga = false,
                    modifier = Modifier.onSizeChanged { toolbarHeight = it.height },
                )
            },
            bottomBar = {
                val selectedEpisodes = remember(episodes) {
                    episodes.filter { it.selected }
                }
                WithCastMiniPlayer(castMiniPlayer.takeIf { selectedEpisodes.isEmpty() }) {
                    SharedAnimeBottomActionMenu(
                        selected = selectedEpisodes,
                        onEpisodeClicked = onEpisodeClicked,
                        onMultiBookmarkClicked = onMultiBookmarkClicked,
                        onMultiFillermarkClicked = onMultiFillermarkClicked,
                        onMultiMarkAsSeenClicked = onMultiMarkAsSeenClicked,
                        onMarkPreviousAsSeenClicked = onMarkPreviousAsSeenClicked,
                        onDownloadEpisode = onDownloadEpisode,
                        onMultiDeleteClicked = onMultiDeleteClicked,
                        onSetDateClicked = onSetDateClicked,
                        onMultiCastClicked = onMultiCastClicked,
                        fillFraction = 1f,
                        alwaysUseExternalPlayer = alwaysUseExternalPlayer,
                    )
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                val isFABVisible = remember(episodes) {
                    episodes.fastAny { !it.episode.seen } && !isAnySelected
                }
                AnimatedVisibility(
                    visible = isFABVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    ExtendedFloatingActionButton(
                        text = {
                            val isWatching = remember(state.episodes) {
                                state.episodes.fastAny { it.episode.seen }
                            }
                            Text(
                                text = stringResource(
                                    if (isWatching) MR.strings.action_resume else MR.strings.action_start,
                                ),
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                            )
                        },
                        onClick = onContinueWatching,
                        expanded = itemListState.shouldExpandFAB(),
                    )
                }
            },
        ) { contentPadding ->
            val topPadding = contentPadding.calculateTopPadding()

            PullRefresh(
                refreshing = state.isRefreshingData,
                onRefresh = onRefresh,
                enabled = !isAnySelected,
                indicatorPadding = PaddingValues(top = topPadding),
            ) {
                val layoutDirection = LocalLayoutDirection.current
                FastScrollLazyVerticalGrid(
                    modifier = Modifier.fillMaxHeight(),
                    state = itemListState,
                    columns = if (gridSize == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(gridSize),
                    contentPadding = PaddingValues(
                        start = GRID_PADDING + contentPadding.calculateStartPadding(layoutDirection),
                        end = GRID_PADDING + contentPadding.calculateEndPadding(layoutDirection),
                        bottom = contentPadding.calculateBottomPadding(),
                    ),
                ) {
                    item(
                        key = EntryScreenItem.INFO_BOX,
                        contentType = EntryScreenItem.INFO_BOX,
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        AnimeInfoBox(
                            isTabletUi = false,
                            appBarPadding = topPadding,
                            anime = state.anime,
                            source = remember { state.source },
                            isStubSource = remember { state.source is StubAnimeSource },
                            onCoverClick = onCoverClicked,
                            doSearch = onSearch,
                            modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                        )
                        // Cast is shown below the genres/tags. Moved to a separate item after DESCRIPTION_WITH_TAG.
                    }

                    item(
                        key = EntryScreenItem.ACTION_ROW,
                        contentType = EntryScreenItem.ACTION_ROW,
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        AnimeActionRow(
                            favorite = state.anime.favorite,
                            trackingCount = state.trackingCount,
                            // AM -->
                            isSyncingTrackers = state.isSyncingTrackers,
                            // <-- AM
                            nextUpdate = nextUpdate,
                            isUserIntervalMode = state.anime.fetchInterval < 0,
                            onAddToLibraryClicked = onAddToLibraryClicked,
                            onWebViewClicked = onWebViewClicked,
                            onWebViewLongClicked = onWebViewLongClicked,
                            onTrackingClicked = onTrackingClicked,
                            onEditIntervalClicked = onEditIntervalClicked,
                            onEditCategory = onEditCategoryClicked,
                            modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                        )
                    }

                    item(
                        key = EntryScreenItem.DESCRIPTION_WITH_TAG,
                        contentType = EntryScreenItem.DESCRIPTION_WITH_TAG,
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        ExpandableAnimeDescription(
                            defaultExpandState = false,
                            description = state.anime.description,
                            tagsProvider = { state.anime.genre },
                            notes = state.anime.notes,
                            onTagSearch = onTagSearch,
                            onCopyTagToClipboard = onCopyTagToClipboard,
                            onEditNotes = onEditNotesClicked,
                            relations = state.relatedAnime,
                            onRelatedClick = onRelatedAnimeClicked,
                            onRelatedLongClick = onRelatedAnimeLongClicked,
                            relatedDisplayMode = relatedAnimeDisplayMode,
                            modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                        )
                    }
                    // Cast row should appear below the genres/tags, but only when trackers are in use
                    if (state.hasLoggedInTrackers && showCast) {
                        item(
                            key = "cast_row",
                            contentType = "cast_row",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            state.anime.cast?.let { castList ->
                                if (castList.isNotEmpty()) {
                                    CastRow(
                                        cast = castList,
                                        modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                    )
                                }
                            }
                        }
                    }
                    // KMK -->
                    if (state.source !is StubAnimeSource &&
                        relatedAnimesEnabled
                    ) {
                        if (expandRelatedAnimes) {
                            if (state.relatedAnimesSorted?.isNotEmpty() != false) {
                                item(
                                    key = "divider_related_animes_top",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) { HorizontalDivider() }
                                item(
                                    key = EntryScreenItem.RELATED_ANIMES,
                                    contentType = EntryScreenItem.RELATED_ANIMES,
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .ignorePadding(offsetGridPaddingPx),
                                    ) {
                                        RelatedAnimeTitle(
                                            title = stringResource(TLMR.strings.pref_source_related_mangas),
                                            subtitle = null,
                                            onClick = onRelatedAnimesScreenClick,
                                            onLongClick = null,
                                            modifier = Modifier
                                                .padding(horizontal = MaterialTheme.padding.medium),
                                        )
                                        RelatedAnimesRow(
                                            relatedAnimes = state.relatedAnimesSorted,
                                            getAnimeState = getAnimeState,
                                            onAnimeClick = onRelatedAnimeClick,
                                            onAnimeLongClick = onRelatedAnimeLongClick,
                                        )
                                    }
                                }
                                item(
                                    key = "divider_related_animes_bottom",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) { HorizontalDivider() }
                            }
                        } else if (!showRelatedAnimesInOverflow) {
                            item(
                                key = EntryScreenItem.RELATED_ANIMES,
                                contentType = EntryScreenItem.RELATED_ANIMES,
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                OutlinedButtonWithArrow(
                                    text = stringResource(TLMR.strings.pref_source_related_mangas)
                                        .uppercase(),
                                    onClick = onRelatedAnimesScreenClick,
                                    modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                )
                            }
                        }
                    }
                    // KMK <--

                    item(
                        key = EntryScreenItem.ITEM_HEADER,
                        contentType = EntryScreenItem.ITEM_HEADER,
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        val missingEpisodesCount = remember(episodes) {
                            episodes.map { it.episode.episodeNumber }.missingEntriesCount()
                        }
                        val missingSeasonsCount = remember(seasons) {
                            seasons.map { it.seasonAnime.anime.seasonNumber }.missingEntriesCount()
                        }
                        ItemHeader(
                            enabled = !isAnySelected,
                            itemCount = when (state.anime.fetchType) {
                                FetchType.Seasons -> seasons.size
                                FetchType.Episodes -> episodes.size
                            },
                            missingItemsCount = if (hideMissingChapters) {
                                0
                            } else {
                                maxOf(
                                    missingEpisodesCount,
                                    missingSeasonsCount,
                                )
                            },
                            onClick = onFilterClicked,
                            isManga = false,
                            fetchType = state.anime.fetchType,
                            modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                        )
                    }

                    when (state.anime.fetchType) {
                        FetchType.Seasons -> {
                            sharedSeasons(
                                anime = state.anime,
                                seasons = seasons,
                                containerHeight = containerHeightPx - toolbarHeight,
                                onSeasonClicked = onSeasonClicked,
                                onClickContinueWatching = onClickContinueWatching,
                                listItemModifier = Modifier.ignorePadding(offsetGridPaddingPx),
                            )
                        }

                        FetchType.Episodes -> {
                            if (state.airingTime > 0L) {
                                item(
                                    key = EntryScreenItem.AIRING_TIME,
                                    contentType = EntryScreenItem.AIRING_TIME,
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    // Handles the second by second countdown
                                    var timer by remember { mutableLongStateOf(state.airingTime) }
                                    LaunchedEffect(key1 = timer) {
                                        if (timer > 0L) {
                                            delay(1000L)
                                            timer -= 1000L
                                        }
                                    }
                                    if (timer > 0L &&
                                        showNextEpisodeAirTime &&
                                        state.anime.status.toInt() != SAnime.COMPLETED
                                    ) {
                                        NextEpisodeAiringListItem(
                                            title = stringResource(
                                                AYMR.strings.display_mode_episode,
                                                formatEpisodeNumber(state.airingEpisodeNumber),
                                            ),
                                            date = formatTime(state.airingTime, useDayFormat = true),
                                            modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                        )
                                    }
                                }
                            }

                            sharedEpisodeItems(
                                anime = state.anime,
                                hideMissingChapters = hideMissingChapters,
                                // AM (FILE_SIZE) -->
                                source = state.source,
                                showFileSize = showFileSize,
                                // <-- AM (FILE_SIZE)
                                episodes = listItem,
                                isAnyEpisodeSelected = episodes.fastAny { it.selected },
                                showSummaries = state.showSummaries,
                                showPreviews = state.showPreviews,
                                showEpisodeTimestamps = showEpisodeTimestamps,
                                episodeSwipeStartAction = episodeSwipeStartAction,
                                episodeSwipeEndAction = episodeSwipeEndAction,
                                onEpisodeClicked = onEpisodeClicked,
                                onDownloadEpisode = onDownloadEpisode,
                                downloadProgressProvider = downloadProgressProvider,
                                onEpisodeSelected = onEpisodeSelected,
                                onEpisodeSwipe = onEpisodeSwipe,
                                itemModifier = Modifier.ignorePadding(offsetGridPaddingPx),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ParameterNaming", "LongMethod")
fun AnimeScreenLargeImpl(
    state: AnimeViewModel.State.Success,
    snackbarHostState: SnackbarHostState,
    nextUpdate: Instant?,
    episodeSwipeStartAction: LibraryPreferences.EpisodeSwipeAction,
    episodeSwipeEndAction: LibraryPreferences.EpisodeSwipeAction,
    showNextEpisodeAirTime: Boolean,
    alwaysUseExternalPlayer: Boolean,
    // AM (FILE_SIZE) -->
    showFileSize: Boolean,
    // <-- AM (FILE_SIZE)
    navigateUp: () -> Unit,
    onEpisodeClicked: (Episode, Boolean) -> Unit,
    onDownloadEpisode: ((List<EpisodeList.Item>, EpisodeDownloadAction) -> Unit)?,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: (() -> Unit)?,

    // For tags menu
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,

    onFilterButtonClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueWatching: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For cover dialog
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onEditIntervalClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,
    // SY -->
    onEditInfoClicked: () -> Unit,
    // SY <--
    changeAnimeSkipIntro: (() -> Unit)?,
    changeAnimeAudioLanguage: (() -> Unit)?,
    changeAnimeAutoDownload: (() -> Unit)?,
    onDetectOpeningsEndingsClicked: (() -> Unit)?,
    onFallbackSourcesClicked: (() -> Unit)?,
    onSettingsClicked: (() -> Unit)?,
    onHosterPriorityClicked: (() -> Unit)?,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Episode>, bookmarked: Boolean) -> Unit,
    onMultiFillermarkClicked: (List<Episode>, fillermarked: Boolean) -> Unit,
    onMultiMarkAsSeenClicked: (List<Episode>, markAsSeen: Boolean) -> Unit,
    onMarkPreviousAsSeenClicked: (Episode) -> Unit,
    onMultiDeleteClicked: (List<Episode>) -> Unit,
    onSetDateClicked: (List<Episode>) -> Unit,
    onMultiCastClicked: ((List<Episode>) -> Unit)?,
    castConnected: Boolean,
    onCastClicked: (() -> Unit)?,
    castMiniPlayer: (@Composable () -> Unit)?,

    // For swipe actions
    onEpisodeSwipe: (EpisodeList.Item, LibraryPreferences.EpisodeSwipeAction) -> Unit,

    // Episode selection
    onEpisodeSelected: (EpisodeList.Item, Boolean, Boolean, Boolean) -> Unit,
    onAllEpisodeSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,

    // Season clicked
    onSeasonClicked: (SeasonAnime) -> Unit,
    onClickContinueWatching: ((SeasonAnime) -> Unit)?,
    // Related anime clicked
    onRelatedAnimeClicked: (Anime) -> Unit,
    onRelatedAnimeLongClicked: (Anime) -> Unit,
    relatedAnimeDisplayMode: LibraryDisplayMode,
    // KMK -->
    getAnimeState: @Composable ((Anime) -> State<Anime>),
    onRelatedAnimesScreenClick: () -> Unit,
    onRelatedAnimeClick: (Anime) -> Unit,
    onRelatedAnimeLongClick: (Anime) -> Unit,
    // KMK <--
    downloadProgressProvider: (Long) -> EpisodeDownloadProgress = { EpisodeDownloadProgress() },
) {
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current

    val seasons = remember(state) { state.processedSeasons }
    val episodes = remember(state) { state.processedEpisodes }
    val listItem = remember(state) { state.episodeListItems }

    val isAnySelected by remember {
        derivedStateOf {
            episodes.fastAny { it.selected }
        }
    }

    val insetPadding = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues()
    var topBarHeight by remember { mutableIntStateOf(0) }
    val offsetGridPaddingPx = with(density) { GRID_PADDING.roundToPx() }
    val gridSize = remember(state.anime) { state.anime.seasonDisplayGridSize }
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val sourcePreferences = remember { context.appGraph.sourcePreferences }
    val libraryPreferences = remember { context.appGraph.libraryPreferences }
    val showEpisodeTimestamps by uiPreferences.showEpisodeTimestamps.collectAsState()
    val hideMissingChapters by libraryPreferences.hideMissingChapters.collectAsState()

    val itemListState = rememberLazyGridState()
    val hasFilters = remember(state) {
        when (state.anime.fetchType) {
            FetchType.Seasons -> state.anime.seasonsFiltered(state.downloadedOnly)
            FetchType.Episodes -> state.anime.episodesFiltered(state.downloadedOnly)
        }
    }

    BackHandler(onBack = {
        if (isAnySelected) {
            onAllEpisodeSelected(false)
        } else {
            navigateUp()
        }
    })
    val relatedAnimesEnabled by sourcePreferences.relatedAnimes.collectAsState()
    val expandRelatedAnimes by uiPreferences.expandRelatedAnimes.collectAsState()
    val showRelatedAnimesInOverflow by uiPreferences.relatedAnimesInOverflow.collectAsState()
    val showCast by uiPreferences.showCast.collectAsState()

    BoxWithConstraints {
        val density = LocalDensity.current
        val containerHeightPx = with(density) { this@BoxWithConstraints.maxHeight.roundToPx() }
        Scaffold(
            topBar = {
                val selectedChapterCount = remember(episodes) {
                    episodes.count { it.selected }
                }
                EntryToolbar(
                    modifier = Modifier.onSizeChanged { topBarHeight = it.height },
                    title = state.anime.title,
                    hasFilters = hasFilters,
                    navigateUp = navigateUp,
                    onClickFilter = onFilterButtonClicked,
                    onClickShare = onShareClicked,
                    onClickDownload = onDownloadActionClicked,
                    castConnected = castConnected,
                    onClickCast = onCastClicked,
                    onClickEditCategory = onEditCategoryClicked,
                    onClickRefresh = onRefresh,
                    onClickMigrate = onMigrateClicked,
                    onClickEditNotes = onEditNotesClicked,
                    onCancelActionMode = { onAllEpisodeSelected(false) },
                    // SY -->
                    onClickEditInfo = onEditInfoClicked.takeIf { state.anime.favorite },
                    // SY <--
                    // KMK -->
                    onClickRelatedAnimes = onRelatedAnimesScreenClick.takeIf {
                        !expandRelatedAnimes &&
                            showRelatedAnimesInOverflow
                    },
                    // KMK <--
                    onClickSettings = onSettingsClicked,
                    onClickHosterPriority = onHosterPriorityClicked,
                    changeAnimeSkipIntro = changeAnimeSkipIntro,
                    changeAnimeAudioLanguage = changeAnimeAudioLanguage,
                    changeAnimeAutoDownload = changeAnimeAutoDownload,
                    onClickDetectOpeningsEndings = onDetectOpeningsEndingsClicked,
                    onClickFallbackSources = onFallbackSourcesClicked,
                    actionModeCounter = selectedChapterCount,
                    onSelectAll = { onAllEpisodeSelected(true) },
                    onInvertSelection = { onInvertSelection() },
                    titleAlphaProvider = { 1f },
                    backgroundAlphaProvider = { 1f },
                    isManga = false,
                )
            },
            bottomBar = {
                val selectedEpisodes = remember(episodes) {
                    episodes.filter { it.selected }
                }
                // Aligned by its own modifier: a wrapper would always be laid out, and the scaffold then drops the
                // navigation bar inset under the FAB
                WithCastMiniPlayer(castMiniPlayer.takeIf { selectedEpisodes.isEmpty() }) {
                    SharedAnimeBottomActionMenu(
                        selected = selectedEpisodes,
                        onEpisodeClicked = onEpisodeClicked,
                        onMultiBookmarkClicked = onMultiBookmarkClicked,
                        onMultiFillermarkClicked = onMultiFillermarkClicked,
                        onMultiMarkAsSeenClicked = onMultiMarkAsSeenClicked,
                        onMarkPreviousAsSeenClicked = onMarkPreviousAsSeenClicked,
                        onDownloadEpisode = onDownloadEpisode,
                        onMultiDeleteClicked = onMultiDeleteClicked,
                        onSetDateClicked = onSetDateClicked,
                        onMultiCastClicked = onMultiCastClicked,
                        fillFraction = 0.5f,
                        alwaysUseExternalPlayer = alwaysUseExternalPlayer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentWidth(Alignment.End),
                    )
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                val isFABVisible = remember(episodes) {
                    episodes.fastAny { !it.episode.seen } && !isAnySelected
                }
                AnimatedVisibility(
                    visible = isFABVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    ExtendedFloatingActionButton(
                        text = {
                            val isWatching = remember(state.episodes) {
                                state.episodes.fastAny { it.episode.seen }
                            }
                            Text(
                                text = stringResource(
                                    if (isWatching) MR.strings.action_resume else MR.strings.action_start,
                                ),
                            )
                        },
                        icon = { Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null) },
                        onClick = onContinueWatching,
                        expanded = itemListState.shouldExpandFAB(),
                    )
                }
            },
        ) { contentPadding ->
            PullRefresh(
                refreshing = state.isRefreshingData,
                onRefresh = onRefresh,
                enabled = !isAnySelected,
                indicatorPadding = PaddingValues(
                    start = insetPadding.calculateStartPadding(layoutDirection),
                    top = with(density) { topBarHeight.toDp() },
                    end = insetPadding.calculateEndPadding(layoutDirection),
                ),
            ) {
                TwoPanelBox(
                    modifier = Modifier.padding(
                        start = contentPadding.calculateStartPadding(layoutDirection),
                        end = contentPadding.calculateEndPadding(layoutDirection),
                    ),
                    startContent = {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = contentPadding.calculateBottomPadding()),
                        ) {
                            AnimeInfoBox(
                                isTabletUi = true,
                                appBarPadding = contentPadding.calculateTopPadding(),
                                anime = state.anime,
                                source = remember { state.source },
                                isStubSource = remember { state.source is StubAnimeSource },
                                onCoverClick = onCoverClicked,
                                doSearch = onSearch,
                            )
                            AnimeActionRow(
                                favorite = state.anime.favorite,
                                trackingCount = state.trackingCount,
                                // AM -->
                                isSyncingTrackers = state.isSyncingTrackers,
                                // <-- AM
                                nextUpdate = nextUpdate,
                                isUserIntervalMode = state.anime.fetchInterval < 0,
                                onAddToLibraryClicked = onAddToLibraryClicked,
                                onWebViewClicked = onWebViewClicked,
                                onWebViewLongClicked = onWebViewLongClicked,
                                onTrackingClicked = onTrackingClicked,
                                onEditIntervalClicked = onEditIntervalClicked,
                                onEditCategory = onEditCategoryClicked,
                            )
                            ExpandableAnimeDescription(
                                defaultExpandState = true,
                                description = state.anime.description,
                                tagsProvider = { state.anime.genre },
                                notes = state.anime.notes,
                                onTagSearch = onTagSearch,
                                onCopyTagToClipboard = onCopyTagToClipboard,
                                onEditNotes = onEditNotesClicked,
                                relations = state.relatedAnime,
                                onRelatedClick = onRelatedAnimeClicked,
                                onRelatedLongClick = onRelatedAnimeLongClicked,
                                relatedDisplayMode = relatedAnimeDisplayMode,
                            )
                            // Cast is shown below the genres/tags on large layout as well,
                            // but only when trackers are in use and there is cast data.
                            if (state.hasLoggedInTrackers && showCast) {
                                state.anime.cast?.let { castList ->
                                    if (castList.isNotEmpty()) {
                                        CastRow(
                                            cast = castList,
                                            modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                        )
                                    }
                                }
                            }
                        }
                    },
                    endContent = {
                        FastScrollLazyVerticalGrid(
                            modifier = Modifier.fillMaxHeight(),
                            state = itemListState,
                            columns = if (gridSize == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(gridSize),
                            contentPadding = PaddingValues(
                                start = GRID_PADDING,
                                end = GRID_PADDING,
                                top = contentPadding.calculateTopPadding(),
                                bottom = contentPadding.calculateBottomPadding(),
                            ),
                        ) {
                            // KMK -->
                            if (state.source !is StubAnimeSource &&
                                relatedAnimesEnabled
                            ) {
                                if (expandRelatedAnimes) {
                                    if (state.relatedAnimesSorted?.isNotEmpty() != false) {
                                        item(
                                            key = EntryScreenItem.RELATED_ANIMES,
                                            contentType = EntryScreenItem.RELATED_ANIMES,
                                            span = { GridItemSpan(maxLineSpan) },
                                        ) {
                                            Column(
                                                modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                            ) {
                                                RelatedAnimeTitle(
                                                    title = stringResource(TLMR.strings.pref_source_related_mangas)
                                                        .uppercase(),
                                                    subtitle = null,
                                                    onClick = onRelatedAnimesScreenClick,
                                                    onLongClick = null,
                                                    modifier = Modifier
                                                        .padding(horizontal = MaterialTheme.padding.medium),
                                                )
                                                RelatedAnimesRow(
                                                    relatedAnimes = state.relatedAnimesSorted,
                                                    getAnimeState = getAnimeState,
                                                    onAnimeClick = onRelatedAnimeClick,
                                                    onAnimeLongClick = onRelatedAnimeLongClick,
                                                )
                                            }
                                        }
                                        item(
                                            key = "divider_related_animes_large",
                                            span = { GridItemSpan(maxLineSpan) },
                                        ) { HorizontalDivider() }
                                    }
                                } else if (!showRelatedAnimesInOverflow) {
                                    item(
                                        key = EntryScreenItem.RELATED_ANIMES,
                                        contentType = EntryScreenItem.RELATED_ANIMES,
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        OutlinedButtonWithArrow(
                                            text = stringResource(TLMR.strings.pref_source_related_mangas),
                                            onClick = onRelatedAnimesScreenClick,
                                            modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                        )
                                    }
                                }
                            }
                            // KMK <--

                            item(
                                key = EntryScreenItem.ITEM_HEADER,
                                contentType = EntryScreenItem.ITEM_HEADER,
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                val missingEpisodesCount = remember(episodes) {
                                    episodes.map { it.episode.episodeNumber }.missingEntriesCount()
                                }
                                val missingSeasonsCount = remember(seasons) {
                                    seasons.map { it.seasonAnime.anime.seasonNumber }.missingEntriesCount()
                                }
                                ItemHeader(
                                    enabled = !isAnySelected,
                                    itemCount = when (state.anime.fetchType) {
                                        FetchType.Seasons -> seasons.size
                                        FetchType.Episodes -> episodes.size
                                    },
                                    missingItemsCount = if (hideMissingChapters) {
                                        0
                                    } else {
                                        maxOf(
                                            missingEpisodesCount,
                                            missingSeasonsCount,
                                        )
                                    },
                                    onClick = onFilterButtonClicked,
                                    isManga = false,
                                    fetchType = state.anime.fetchType,
                                    modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                )
                            }

                            when (state.anime.fetchType) {
                                FetchType.Seasons -> {
                                    sharedSeasons(
                                        anime = state.anime,
                                        seasons = seasons,
                                        containerHeight = containerHeightPx - topBarHeight,
                                        onSeasonClicked = onSeasonClicked,
                                        onClickContinueWatching = onClickContinueWatching,
                                        listItemModifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                    )
                                }

                                FetchType.Episodes -> {
                                    if (state.airingTime > 0L) {
                                        item(
                                            key = EntryScreenItem.AIRING_TIME,
                                            contentType = EntryScreenItem.AIRING_TIME,
                                        ) {
                                            // Handles the second by second countdown reseting
                                            var timer by remember { mutableLongStateOf(state.airingTime) }
                                            LaunchedEffect(key1 = timer) {
                                                if (timer > 0L) {
                                                    delay(1000L)
                                                    timer -= 1000L
                                                }
                                            }
                                            if (timer > 0L &&
                                                showNextEpisodeAirTime &&
                                                state.anime.status.toInt() != SAnime.COMPLETED
                                            ) {
                                                NextEpisodeAiringListItem(
                                                    title = stringResource(
                                                        AYMR.strings.display_mode_episode,
                                                        formatEpisodeNumber(state.airingEpisodeNumber),
                                                    ),
                                                    date = formatTime(state.airingTime, useDayFormat = true),
                                                    modifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                                )
                                            }
                                        }
                                    }

                                    sharedEpisodeItems(
                                        anime = state.anime,
                                        hideMissingChapters = hideMissingChapters,
                                        // AM (FILE_SIZE) -->
                                        source = state.source,
                                        showFileSize = showFileSize,
                                        // <-- AM (FILE_SIZE)
                                        episodes = listItem,
                                        isAnyEpisodeSelected = episodes.fastAny { it.selected },
                                        showSummaries = state.showSummaries,
                                        showPreviews = state.showPreviews,
                                        episodeSwipeStartAction = episodeSwipeStartAction,
                                        episodeSwipeEndAction = episodeSwipeEndAction,
                                        onEpisodeClicked = onEpisodeClicked,
                                        onDownloadEpisode = onDownloadEpisode,
                                        downloadProgressProvider = downloadProgressProvider,
                                        onEpisodeSelected = onEpisodeSelected,
                                        onEpisodeSwipe = onEpisodeSwipe,
                                        itemModifier = Modifier.ignorePadding(offsetGridPaddingPx),
                                        showEpisodeTimestamps = showEpisodeTimestamps,
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

// Laid out only with a mini player: an empty wrapper still takes the bottom bar slot.
@Composable
private fun WithCastMiniPlayer(castMiniPlayer: (@Composable () -> Unit)?, content: @Composable () -> Unit) {
    if (castMiniPlayer == null) {
        content()
        return
    }
    Column {
        castMiniPlayer()
        content()
    }
}

@Composable
private fun SharedAnimeBottomActionMenu(
    selected: List<EpisodeList.Item>,
    onEpisodeClicked: (Episode, Boolean) -> Unit,
    onMultiBookmarkClicked: (List<Episode>, bookmarked: Boolean) -> Unit,
    onMultiFillermarkClicked: (List<Episode>, fillermarked: Boolean) -> Unit,
    onMultiMarkAsSeenClicked: (List<Episode>, markAsSeen: Boolean) -> Unit,
    onMarkPreviousAsSeenClicked: (Episode) -> Unit,
    onDownloadEpisode: ((List<EpisodeList.Item>, EpisodeDownloadAction) -> Unit)?,
    onMultiDeleteClicked: (List<Episode>) -> Unit,
    onSetDateClicked: (List<Episode>) -> Unit,
    onMultiCastClicked: ((List<Episode>) -> Unit)?,
    fillFraction: Float,
    alwaysUseExternalPlayer: Boolean,
    modifier: Modifier = Modifier,
) {
    EntryBottomActionMenu(
        visible = selected.isNotEmpty(),
        modifier = modifier.fillMaxWidth(fillFraction),
        onBookmarkClicked = {
            onMultiBookmarkClicked.invoke(selected.fastMap { it.episode }, true)
        }.takeIf { selected.fastAny { !it.episode.bookmark } },
        onRemoveBookmarkClicked = {
            onMultiBookmarkClicked.invoke(selected.fastMap { it.episode }, false)
        }.takeIf { selected.fastAll { it.episode.bookmark } },
        onFillermarkClicked = {
            onMultiFillermarkClicked.invoke(selected.fastMap { it.episode }, true)
        }.takeIf { selected.fastAny { !it.episode.fillermark } },
        onRemoveFillermarkClicked = {
            onMultiFillermarkClicked.invoke(selected.fastMap { it.episode }, false)
        }.takeIf { selected.fastAll { it.episode.fillermark } },
        onMarkAsViewedClicked = {
            onMultiMarkAsSeenClicked(selected.fastMap { it.episode }, true)
        }.takeIf { selected.fastAny { !it.episode.seen } },
        onMarkAsUnviewedClicked = {
            onMultiMarkAsSeenClicked(selected.fastMap { it.episode }, false)
        }.takeIf { selected.fastAny { it.episode.seen || it.episode.lastSecondSeen > 0L } },
        onMarkPreviousAsViewedClicked = {
            onMarkPreviousAsSeenClicked(selected[0].episode)
        }.takeIf { selected.size == 1 },
        onDownloadClicked = {
            onDownloadEpisode!!(selected.toList(), EpisodeDownloadAction.START)
        }.takeIf {
            onDownloadEpisode != null && selected.fastAny { it.downloadState != AnimeDownload.State.DOWNLOADED }
        },
        onDeleteClicked = {
            onMultiDeleteClicked(selected.fastMap { it.episode })
        }.takeIf {
            onDownloadEpisode != null && selected.fastAny { it.downloadState == AnimeDownload.State.DOWNLOADED }
        },
        onExternalClicked = {
            onEpisodeClicked(selected.fastMap { it.episode }.first(), true)
        }.takeIf { !alwaysUseExternalPlayer && selected.size == 1 },
        onInternalClicked = {
            onEpisodeClicked(selected.fastMap { it.episode }.first(), true)
        }.takeIf { alwaysUseExternalPlayer && selected.size == 1 },
        onSetDateClicked = {
            onSetDateClicked(selected.fastMap { it.episode })
        },
        onCastClicked = onMultiCastClicked?.let { cast -> { cast(selected.fastMap { it.episode }) } },
        isManga = false,
    )
}

private fun LazyGridScope.sharedSeasons(
    anime: Anime,
    seasons: List<AnimeSeasonItem>,
    containerHeight: Int,
    onSeasonClicked: (SeasonAnime) -> Unit,
    onClickContinueWatching: ((SeasonAnime) -> Unit)?,
    listItemModifier: Modifier = Modifier,
) {
    items(
        items = seasons,
        key = { season -> season.seasonAnime.anime },
        span = { GridItemSpan(if (anime.seasonDisplayGridMode == SeasonDisplayMode.List) maxLineSpan else 1) },
    ) { item ->
        AnimeSeasonListItem(
            anime = anime,
            item = item,
            containerHeight = containerHeight,
            onSeasonClicked = onSeasonClicked,
            onClickContinueWatching = onClickContinueWatching,
            listItemModifier = listItemModifier,
        )
    }
}

private fun LazyGridScope.sharedEpisodeItems(
    anime: Anime,
    hideMissingChapters: Boolean,
    // AM (FILE_SIZE) -->
    source: AnimeSource,
    showFileSize: Boolean,
    // <-- AM (FILE_SIZE)
    episodes: List<EpisodeList>,
    isAnyEpisodeSelected: Boolean,
    showSummaries: Boolean,
    showPreviews: Boolean,
    showEpisodeTimestamps: Boolean,
    episodeSwipeStartAction: LibraryPreferences.EpisodeSwipeAction,
    episodeSwipeEndAction: LibraryPreferences.EpisodeSwipeAction,
    onEpisodeClicked: (Episode, Boolean) -> Unit,
    onDownloadEpisode: ((List<EpisodeList.Item>, EpisodeDownloadAction) -> Unit)?,
    downloadProgressProvider: (Long) -> EpisodeDownloadProgress = { EpisodeDownloadProgress() },
    onEpisodeSelected: (EpisodeList.Item, Boolean, Boolean, Boolean) -> Unit,
    onEpisodeSwipe: (EpisodeList.Item, LibraryPreferences.EpisodeSwipeAction) -> Unit,
    itemModifier: Modifier = Modifier,
) {
    items(
        items = episodes,
        key = { episodeItem ->
            when (episodeItem) {
                is EpisodeList.MissingCount -> "missing-count-${episodeItem.id}"
                is EpisodeList.Item -> "episode-${episodeItem.id}"
            }
        },
        contentType = { EntryScreenItem.ITEM },
        span = { GridItemSpan(maxLineSpan) },
    ) { episodeItem ->
        val haptic = LocalHapticFeedback.current

        when (episodeItem) {
            is EpisodeList.MissingCount -> {
                if (!hideMissingChapters) {
                    MissingItemCountListItem(
                        count = episodeItem.count,
                        modifier = itemModifier,
                    )
                }
            }

            is EpisodeList.Item -> {
                // AM (FILE_SIZE) -->
                val isEpisodeDownloaded = episodeItem.downloadState == AnimeDownload.State.DOWNLOADED
                // Keyed on the download state: a deleted or re-downloaded episode has a different file
                var fileSizeAsync: Long? by remember(episodeItem.id, episodeItem.downloadState) {
                    mutableStateOf(episodeItem.fileSize)
                }
                if (isEpisodeDownloaded && showFileSize && fileSizeAsync == null) {
                    val context = LocalContext.current
                    LaunchedEffect(episodeItem, Unit) {
                        fileSizeAsync = withIOContext {
                            context.appGraph.animeDownloadProvider.getEpisodeFileSize(
                                episodeItem.episode.name,
                                episodeItem.episode.url,
                                episodeItem.episode.scanlator,
                                // AM (CUSTOM_INFORMATION) -->
                                anime.ogTitle,
                                // <-- AM (CUSTOM_INFORMATION)
                                source,
                            )
                        }
                        episodeItem.fileSize = fileSizeAsync
                    }
                }
                // <-- AM (FILE_SIZE)
                AnimeEpisodeListItem(
                    title = if (anime.displayMode == Anime.EPISODE_DISPLAY_NUMBER) {
                        stringResource(
                            AYMR.strings.display_mode_episode,
                            formatEpisodeNumber(episodeItem.episode.episodeNumber),
                        )
                    } else {
                        episodeItem.episode.name
                    },
                    date = if (showEpisodeTimestamps) {
                        relativeDateTimeText(
                            episodeItem.episode.dateUploadOverride.takeIf { it > 0 }
                                ?: episodeItem.episode.dateUpload,
                        )
                    } else {
                        null
                    },
                    watchProgress = episodeItem.episode.lastSecondSeen
                        .takeIf { !episodeItem.episode.seen && it > 0L }
                        ?.let {
                            stringResource(
                                AYMR.strings.episode_progress,
                                formatTime(it),
                                formatTime(episodeItem.episode.totalSeconds),
                            )
                        },
                    scanlator = episodeItem.episode.scanlator.takeIf { !it.isNullOrBlank() },
                    summary = episodeItem.episode.summary.takeIf { !it.isNullOrBlank() && showSummaries },
                    previewUrl = episodeItem.episode.previewUrl.takeIf { !it.isNullOrBlank() && showPreviews },
                    seen = episodeItem.episode.seen,
                    bookmark = episodeItem.episode.bookmark,
                    fillermark = episodeItem.episode.fillermark,
                    selected = episodeItem.selected,
                    isAnyEpisodeSelected = isAnyEpisodeSelected,
                    downloadIndicatorEnabled = !isAnyEpisodeSelected && !anime.isLocal(),
                    downloadStateProvider = { episodeItem.downloadState },
                    downloadProgressProvider = { downloadProgressProvider(episodeItem.id) },
                    episodeSwipeStartAction = episodeSwipeStartAction,
                    episodeSwipeEndAction = episodeSwipeEndAction,
                    onLongClick = {
                        onEpisodeSelected(episodeItem, !episodeItem.selected, true, true)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onClick = {
                        onEpisodeItemClick(
                            episodeItem = episodeItem,
                            isAnyEpisodeSelected = isAnyEpisodeSelected,
                            onToggleSelection = { onEpisodeSelected(episodeItem, !episodeItem.selected, true, false) },
                            onEpisodeClicked = onEpisodeClicked,
                        )
                    },
                    onDownloadClick = if (onDownloadEpisode != null) {
                        { onDownloadEpisode(listOf(episodeItem), it) }
                    } else {
                        null
                    },
                    onEpisodeSwipe = {
                        onEpisodeSwipe(episodeItem, it)
                    },
                    modifier = itemModifier,
                    // AM (FILE_SIZE) -->
                    fileSize = fileSizeAsync,
                    // <-- AM (FILE_SIZE)
                )
            }
        }
    }
}

private fun onEpisodeItemClick(
    episodeItem: EpisodeList.Item,
    isAnyEpisodeSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
    onEpisodeClicked: (Episode, Boolean) -> Unit,
) {
    when {
        episodeItem.selected -> onToggleSelection(false)
        isAnyEpisodeSelected -> onToggleSelection(true)
        else -> onEpisodeClicked(episodeItem.episode, false)
    }
}

private fun formatTime(milliseconds: Long, useDayFormat: Boolean = false): String {
    return if (useDayFormat) {
        String.format(
            "Airing in %02dd %02dh %02dm %02ds",
            TimeUnit.MILLISECONDS.toDays(milliseconds),
            TimeUnit.MILLISECONDS.toHours(milliseconds) -
                TimeUnit.DAYS.toHours(TimeUnit.MILLISECONDS.toDays(milliseconds)),
            TimeUnit.MILLISECONDS.toMinutes(milliseconds) -
                TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(milliseconds)),
            TimeUnit.MILLISECONDS.toSeconds(milliseconds) -
                TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(milliseconds)),
        )
    } else if (milliseconds > 3600000L) {
        String.format(
            "%d:%02d:%02d",
            TimeUnit.MILLISECONDS.toHours(milliseconds),
            TimeUnit.MILLISECONDS.toMinutes(milliseconds) -
                TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(milliseconds)),
            TimeUnit.MILLISECONDS.toSeconds(milliseconds) -
                TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(milliseconds)),
        )
    } else {
        String.format(
            "%d:%02d",
            TimeUnit.MILLISECONDS.toMinutes(milliseconds),
            TimeUnit.MILLISECONDS.toSeconds(milliseconds) -
                TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(milliseconds)),
        )
    }
}

private val GRID_PADDING = 14.dp
private fun Modifier.ignorePadding(gridPadding: Int) = layout { measurable, constraints ->
    val looseConstraints = constraints.offset(gridPadding * 2, 0)
    val placeable = measurable.measure(looseConstraints)

    layout(placeable.width, placeable.height) {
        placeable.placeRelative(0, 0)
    }
}
