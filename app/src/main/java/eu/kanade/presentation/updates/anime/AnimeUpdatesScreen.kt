package eu.kanade.presentation.updates.anime

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Input
import androidx.compose.material.icons.automirrored.outlined.LabelOff
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import eu.kanade.presentation.entries.anime.components.EpisodeDownloadAction
import eu.kanade.presentation.updates.UpdatesBarAction
import eu.kanade.presentation.updates.UpdatesFloatingActionBar
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesItem
import eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.BookmarkAdd
import mihon.icons.materialsymbols.rounded.BookmarkRemove
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.RemoveDone
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus
import kotlin.time.Duration.Companion.seconds

@Composable
fun AnimeUpdateScreen(
    state: AnimeUpdatesViewModel.State,
    refreshFailed: Boolean,
    lastUpdated: Long,
    onClickCover: (AnimeUpdatesItem) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
    onUpdateLibrary: () -> Boolean,
    onDownloadEpisode: (List<AnimeUpdatesItem>, EpisodeDownloadAction) -> Unit,
    onMultiBookmarkClicked: (List<AnimeUpdatesItem>, bookmark: Boolean) -> Unit,
    onMultiFillermarkClicked: (List<AnimeUpdatesItem>, fillermark: Boolean) -> Unit,
    onMultiMarkAsSeenClicked: (List<AnimeUpdatesItem>, seen: Boolean) -> Unit,
    onMultiDeleteClicked: (List<AnimeUpdatesItem>) -> Unit,
    onUpdateSelected: (AnimeUpdatesItem, Boolean, Boolean, Boolean) -> Unit,
    onOpenEpisode: (AnimeUpdatesItem, altPlayer: Boolean) -> Unit,
) {
    BackHandler(enabled = state.selectionMode, onBack = { onSelectAll(false) })

    val appleColors = LocalAppleColors.current
    val tabletUi = isTabletUi()

    Scaffold(
        containerColor = appleColors.groupedBackground,
        bottomBar = {
            AnimeUpdatesBottomBar(
                selected = state.selected,
                onDownloadEpisode = onDownloadEpisode,
                onMultiBookmarkClicked = onMultiBookmarkClicked,
                onMultiFillermarkClicked = onMultiFillermarkClicked,
                onMultiMarkAsSeenClicked = onMultiMarkAsSeenClicked,
                onMultiDeleteClicked = onMultiDeleteClicked,
                onOpenEpisode = onOpenEpisode,
            )
        },
    ) { contentPadding ->
        when {
            state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))

            state.items.isEmpty() -> EmptyScreen(
                stringRes = MR.strings.information_no_recent,
                modifier = Modifier.padding(contentPadding),
            )

            else -> {
                val scope = rememberCoroutineScope()
                var isRefreshing by remember { mutableStateOf(false) }
                val extraBottomPadding = if (state.selectionMode) {
                    0.dp
                } else if (tabletUi) {
                    24.dp
                } else {
                    96.dp
                }

                PullRefresh(
                    refreshing = isRefreshing,
                    errorMessage = if (refreshFailed) stringResource(MR.strings.internal_error) else null,
                    onRefresh = {
                        val started = onUpdateLibrary()
                        if (!started) return@PullRefresh
                        scope.launch {
                            // Fake refresh status but hide it after a second as it's a long running task
                            isRefreshing = true
                            delay(1.seconds)
                            isRefreshing = false
                        }
                    },
                    enabled = !state.selectionMode,
                    indicatorPadding = contentPadding,
                ) {
                    FastScrollLazyColumn(
                        contentPadding = contentPadding + PaddingValues(bottom = extraBottomPadding),
                    ) {
                        animeUpdatesLastUpdatedItem(lastUpdated)

                        animeUpdatesUiItems(
                            uiModels = state.getUiModel(),
                            selectionMode = state.selectionMode,
                            onUpdateSelected = onUpdateSelected,
                            onClickCover = onClickCover,
                            onClickUpdate = onOpenEpisode,
                            onDownloadEpisode = onDownloadEpisode,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeUpdatesBottomBar(
    selected: List<AnimeUpdatesItem>,
    onDownloadEpisode: (List<AnimeUpdatesItem>, EpisodeDownloadAction) -> Unit,
    onMultiBookmarkClicked: (List<AnimeUpdatesItem>, bookmark: Boolean) -> Unit,
    onMultiFillermarkClicked: (List<AnimeUpdatesItem>, fillermark: Boolean) -> Unit,
    onMultiMarkAsSeenClicked: (List<AnimeUpdatesItem>, seen: Boolean) -> Unit,
    onMultiDeleteClicked: (List<AnimeUpdatesItem>) -> Unit,
    onOpenEpisode: (AnimeUpdatesItem, altPlayer: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val playerPreferences = remember(context) { context.appGraph.playerPreferences }
    val alwaysExternal = playerPreferences.alwaysUseExternalPlayer().get()

    val bookmarkLabel = stringResource(AYMR.strings.action_bookmark_episode)
    val removeBookmarkLabel = stringResource(AYMR.strings.action_remove_bookmark_episode)
    val fillermarkLabel = stringResource(AYMR.strings.action_fillermark_episode)
    val removeFillermarkLabel = stringResource(AYMR.strings.action_remove_fillermark_episode)
    val markSeenLabel = stringResource(AYMR.strings.action_mark_as_seen)
    val markUnseenLabel = stringResource(AYMR.strings.action_mark_as_unseen)
    val downloadLabel = stringResource(MR.strings.action_download)
    val deleteLabel = stringResource(MR.strings.action_delete)
    val playExternallyLabel = stringResource(AYMR.strings.action_play_externally)
    val playInternallyLabel = stringResource(AYMR.strings.action_play_internally)

    val actions = buildList {
        if (selected.fastAny { !it.update.bookmark }) {
            add(
                UpdatesBarAction(
                    title = bookmarkLabel,
                    icon = MaterialSymbols.Rounded.BookmarkAdd,
                    onClick = { onMultiBookmarkClicked(selected, true) },
                ),
            )
        }
        if (selected.fastAll { it.update.bookmark }) {
            add(
                UpdatesBarAction(
                    title = removeBookmarkLabel,
                    icon = MaterialSymbols.Rounded.BookmarkRemove,
                    onClick = { onMultiBookmarkClicked(selected, false) },
                ),
            )
        }
        if (selected.fastAny { !it.update.fillermark }) {
            add(
                UpdatesBarAction(
                    title = fillermarkLabel,
                    icon = Icons.Outlined.NewLabel,
                    onClick = { onMultiFillermarkClicked(selected, true) },
                ),
            )
        }
        if (selected.fastAll { it.update.fillermark }) {
            add(
                UpdatesBarAction(
                    title = removeFillermarkLabel,
                    icon = Icons.AutoMirrored.Outlined.LabelOff,
                    onClick = { onMultiFillermarkClicked(selected, false) },
                ),
            )
        }
        if (selected.fastAny { !it.update.seen }) {
            add(
                UpdatesBarAction(
                    title = markSeenLabel,
                    icon = MaterialSymbols.Rounded.DoneAll,
                    onClick = { onMultiMarkAsSeenClicked(selected, true) },
                ),
            )
        }
        if (selected.fastAny { it.update.seen || it.update.lastSecondSeen > 0L }) {
            add(
                UpdatesBarAction(
                    title = markUnseenLabel,
                    icon = MaterialSymbols.Rounded.RemoveDone,
                    onClick = { onMultiMarkAsSeenClicked(selected, false) },
                ),
            )
        }
        if (selected.fastAny { it.downloadStateProvider() != AnimeDownload.State.DOWNLOADED }) {
            add(
                UpdatesBarAction(
                    title = downloadLabel,
                    icon = MaterialSymbols.Rounded.Download,
                    onClick = { onDownloadEpisode(selected, EpisodeDownloadAction.START) },
                ),
            )
        }
        if (selected.fastAny { it.downloadStateProvider() == AnimeDownload.State.DOWNLOADED }) {
            add(
                UpdatesBarAction(
                    title = deleteLabel,
                    icon = MaterialSymbols.Rounded.Delete,
                    onClick = { onMultiDeleteClicked(selected) },
                ),
            )
        }
        if (!alwaysExternal && selected.size == 1) {
            add(
                UpdatesBarAction(
                    title = playExternallyLabel,
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    onClick = { onOpenEpisode(selected[0], true) },
                ),
            )
        }
        if (alwaysExternal && selected.size == 1) {
            add(
                UpdatesBarAction(
                    title = playInternallyLabel,
                    icon = Icons.AutoMirrored.Outlined.Input,
                    onClick = { onOpenEpisode(selected[0], true) },
                ),
            )
        }
    }

    UpdatesFloatingActionBar(
        visible = selected.isNotEmpty(),
        actions = actions,
        modifier = Modifier.fillMaxWidth(),
    )
}

sealed interface AnimeUpdatesUiModel {
    data class Header(val date: LocalDate) : AnimeUpdatesUiModel
    data class Item(val item: AnimeUpdatesItem) : AnimeUpdatesUiModel
}
