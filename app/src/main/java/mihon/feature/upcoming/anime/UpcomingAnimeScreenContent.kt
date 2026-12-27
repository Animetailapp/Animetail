package mihon.feature.upcoming.anime

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.calendar.firstDayOfWeekOf
import eu.kanade.presentation.components.calendar.rememberToday
import eu.kanade.presentation.updates.components.CompactRowDesign
import eu.kanade.presentation.updates.components.DayPosition
import eu.kanade.presentation.updates.components.UpdatesDisplaySheet
import eu.kanade.presentation.updates.components.rememberCompactRowDesign
import eu.kanade.presentation.updates.components.rememberShowGenres
import eu.kanade.tachiyomi.core.common.Constants
import eu.kanade.tachiyomi.ui.updates.updatesLayoutAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import mihon.core.navigation.LocalNavigator
import mihon.domain.upcoming.anime.model.UpcomingAnime
import mihon.feature.upcoming.UpcomingUiModel
import mihon.feature.upcoming.components.CalendarPanelState
import mihon.feature.upcoming.components.CollapseOnScroll
import mihon.feature.upcoming.components.UpcomingCalendarPanel
import mihon.feature.upcoming.components.UpcomingCard
import mihon.feature.upcoming.components.UpcomingCompactRow
import mihon.feature.upcoming.components.rememberCalendarPanelState
import mihon.feature.upcoming.components.smoothScrollToItem
import mihon.feature.upcoming.components.upcomingItems
import mihon.presentation.core.util.isTabletUi
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.updates.model.ReleaseScreen
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.TwoPanelBox
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active

private const val MAX_GENRES = 3
private const val HIGHLIGHT_MILLIS = 1200L

@Composable
fun UpcomingAnimeScreenContent(
    state: UpcomingAnimeViewModel.State,
    setSelectedYearMonth: (YearMonth) -> Unit,
    onClickUpcoming: (anime: Anime) -> Unit,
    onClickFilter: () -> Unit,
    hasActiveFilters: Boolean,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val panelState = rememberCalendarPanelState()
    CollapseOnScroll(listState, panelState)
    var highlightedDay by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(highlightedDay) {
        if (highlightedDay != null) {
            delay(HIGHLIGHT_MILLIS)
            highlightedDay = null
        }
    }
    val onClickDay: (LocalDate, Int) -> Unit = { date, offset ->
        state.headerIndexes[date]?.let {
            highlightedDay = date
            scope.launch {
                listState.smoothScrollToItem(it + offset)
            }
        }
    }
    Scaffold(
        topBar = {
            UpcomingToolbar(
                hasFilters = hasActiveFilters,
                onClickFilter = onClickFilter,
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        if (isTabletUi()) {
            UpcomingAnimeScreenLargeImpl(
                listState = listState,
                panelState = panelState,
                items = state.items,
                events = state.events,
                highlightedDay = highlightedDay,
                paddingValues = paddingValues,
                selectedYearMonth = state.selectedYearMonth,
                setSelectedYearMonth = setSelectedYearMonth,
                onClickDay = { onClickDay(it, 0) },
                onClickUpcoming = onClickUpcoming,
            )
        } else {
            UpcomingAnimeScreenSmallImpl(
                listState = listState,
                panelState = panelState,
                items = state.items,
                events = state.events,
                highlightedDay = highlightedDay,
                paddingValues = paddingValues,
                selectedYearMonth = state.selectedYearMonth,
                setSelectedYearMonth = setSelectedYearMonth,
                onClickDay = { onClickDay(it, 1) },
                onClickUpcoming = onClickUpcoming,
            )
        }
    }
}

@Composable
private fun UpcomingToolbar(
    hasFilters: Boolean,
    onClickFilter: () -> Unit,
) {
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    var showDisplaySheet by remember { mutableStateOf(false) }

    if (showDisplaySheet) UpdatesDisplaySheet(ReleaseScreen.UPCOMING, onDismissRequest = { showDisplaySheet = false })
    AppBar(
        title = stringResource(MR.strings.label_upcoming),
        navigateUp = navigator::pop,
        actions = {
            AppBarActions(
                listOf(
                    updatesLayoutAction(ReleaseScreen.UPCOMING),
                    AppBar.Action(
                        title = stringResource(MR.strings.action_filter),
                        icon = Icons.Outlined.FilterList,
                        iconTint = if (hasFilters) MaterialTheme.colorScheme.active else LocalContentColor.current,
                        onClick = onClickFilter,
                    ),
                    AppBar.Action(
                        title = stringResource(MR.strings.upcoming_guide),
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        onClick = { uriHandler.openUri(Constants.URL_HELP_UPCOMING) },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(MR.strings.action_display),
                        onClick = { showDisplaySheet = true },
                    ),
                ),
            )
        },
    )
}

@Composable
private fun UpcomingAnimeScreenSmallImpl(
    listState: LazyListState,
    panelState: CalendarPanelState,
    items: List<UpcomingUiModel<UpcomingAnime>>,
    events: Map<LocalDate, Int>,
    highlightedDay: LocalDate?,
    paddingValues: PaddingValues,
    selectedYearMonth: YearMonth,
    setSelectedYearMonth: (YearMonth) -> Unit,
    onClickDay: (LocalDate) -> Unit,
    onClickUpcoming: (anime: Anime) -> Unit,
) {
    val today = rememberToday()
    val compactDesign = rememberCompactRowDesign(ReleaseScreen.UPCOMING)
    val firstDayOfWeek = firstDayOfWeekOf(LocalLocale.current.platformLocale)

    Column(modifier = Modifier.padding(top = paddingValues.calculateTopPadding())) {
        UpcomingCalendarPanel(
            state = panelState,
            selectedYearMonth = selectedYearMonth,
            events = events,
            setSelectedYearMonth = setSelectedYearMonth,
            onClickDay = onClickDay,
        )
        FastScrollLazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = paddingValues.calculateBottomPadding()),
            state = listState,
        ) {
            item(key = "next-episode") {
                NextEpisodeShortcut(
                    items = items,
                    onClickDay = onClickDay,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp),
                )
            }
            upcomingItems(
                items = items,
                today = today,
                firstDayOfWeek = firstDayOfWeek,
                highlightedDay = highlightedDay,
                releaseKey = { it.anime.id },
            ) { item, dayPosition ->
                AnimeRelease(item, dayPosition, compactDesign, onClickUpcoming)
            }
        }
    }
}

@Composable
private fun UpcomingAnimeScreenLargeImpl(
    listState: LazyListState,
    panelState: CalendarPanelState,
    items: List<UpcomingUiModel<UpcomingAnime>>,
    events: Map<LocalDate, Int>,
    highlightedDay: LocalDate?,
    paddingValues: PaddingValues,
    selectedYearMonth: YearMonth,
    setSelectedYearMonth: (YearMonth) -> Unit,
    onClickDay: (LocalDate) -> Unit,
    onClickUpcoming: (anime: Anime) -> Unit,
) {
    TwoPanelBox(
        modifier = Modifier.padding(paddingValues),
        startContent = {
            Column {
                UpcomingCalendarPanel(
                    state = panelState,
                    selectedYearMonth = selectedYearMonth,
                    events = events,
                    setSelectedYearMonth = setSelectedYearMonth,
                    onClickDay = onClickDay,
                )
                NextEpisodeShortcut(
                    items = items,
                    onClickDay = onClickDay,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )
            }
        },
        endContent = {
            val today = rememberToday()
            val compactDesign = rememberCompactRowDesign(ReleaseScreen.UPCOMING)
            val firstDayOfWeek = firstDayOfWeekOf(LocalLocale.current.platformLocale)

            FastScrollLazyColumn(state = listState) {
                upcomingItems(
                    items = items,
                    today = today,
                    firstDayOfWeek = firstDayOfWeek,
                    highlightedDay = highlightedDay,
                    releaseKey = { it.anime.id },
                ) { item, dayPosition ->
                    AnimeRelease(item, dayPosition, compactDesign, onClickUpcoming)
                }
            }
        },
    )
}

@Composable
private fun AnimeRelease(
    item: UpcomingUiModel.Item<UpcomingAnime>,
    dayPosition: DayPosition,
    compactDesign: CompactRowDesign?,
    onClickUpcoming: (anime: Anime) -> Unit,
) {
    val anime = item.value.anime
    val showGenres = rememberShowGenres(ReleaseScreen.UPCOMING)
    val genres = if (showGenres) anime.genre.orEmpty().take(MAX_GENRES) else emptyList()
    val episode = item.value.episodeNumber?.let {
        stringResource(AYMR.strings.display_mode_episode, it.toString())
    }
    if (compactDesign != null) {
        UpcomingCompactRow(
            coverData = anime.asAnimeCover(),
            title = anime.title,
            time = anime.airingTimeOn(item.releaseDate),
            subtitle = episode,
            genres = genres,
            dayPosition = dayPosition,
            design = compactDesign,
            onClick = { onClickUpcoming(anime) },
        )
    } else {
        UpcomingCard(
            coverData = anime.asAnimeCover(),
            title = anime.title,
            time = anime.airingTimeOn(item.releaseDate),
            subtitle = episode,
            genres = genres,
            onClick = { onClickUpcoming(anime) },
        )
    }
}
