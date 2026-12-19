package eu.kanade.presentation.updates.manga

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import eu.kanade.presentation.entries.manga.components.ChapterDownloadAction
import eu.kanade.presentation.updates.UpdatesBarAction
import eu.kanade.presentation.updates.UpdatesFloatingActionBar
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.ui.updates.manga.MangaUpdatesItem
import eu.kanade.tachiyomi.ui.updates.manga.MangaUpdatesViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.BookmarkAdd
import mihon.icons.materialsymbols.rounded.BookmarkRemove
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.RemoveDone
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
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
fun MangaUpdateScreen(
    state: MangaUpdatesViewModel.State,
    refreshFailed: Boolean,
    lastUpdated: Long,
    onClickCover: (MangaUpdatesItem) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
    onUpdateLibrary: () -> Boolean,
    onDownloadChapter: (List<MangaUpdatesItem>, ChapterDownloadAction) -> Unit,
    onMultiBookmarkClicked: (List<MangaUpdatesItem>, bookmark: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<MangaUpdatesItem>, read: Boolean) -> Unit,
    onMultiDeleteClicked: (List<MangaUpdatesItem>) -> Unit,
    onUpdateSelected: (MangaUpdatesItem, Boolean, Boolean) -> Unit,
    onOpenChapter: (MangaUpdatesItem) -> Unit,
) {
    BackHandler(enabled = state.selectionMode, onBack = { onSelectAll(false) })

    val appleColors = LocalAppleColors.current
    val tabletUi = isTabletUi()

    Scaffold(
        containerColor = appleColors.groupedBackground,
        bottomBar = {
            MangaUpdatesBottomBar(
                selected = state.selected,
                onDownloadChapter = onDownloadChapter,
                onMultiBookmarkClicked = onMultiBookmarkClicked,
                onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
                onMultiDeleteClicked = onMultiDeleteClicked,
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
                        mangaUpdatesLastUpdatedItem(lastUpdated)

                        mangaUpdatesUiItems(
                            uiModels = state.getUiModel(),
                            selectionMode = state.selectionMode,
                            onUpdateSelected = onUpdateSelected,
                            onClickCover = onClickCover,
                            onClickUpdate = onOpenChapter,
                            onDownloadChapter = onDownloadChapter,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MangaUpdatesBottomBar(
    selected: List<MangaUpdatesItem>,
    onDownloadChapter: (List<MangaUpdatesItem>, ChapterDownloadAction) -> Unit,
    onMultiBookmarkClicked: (List<MangaUpdatesItem>, bookmark: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<MangaUpdatesItem>, read: Boolean) -> Unit,
    onMultiDeleteClicked: (List<MangaUpdatesItem>) -> Unit,
) {
    val bookmarkLabel = stringResource(MR.strings.action_bookmark)
    val removeBookmarkLabel = stringResource(MR.strings.action_remove_bookmark)
    val markReadLabel = stringResource(MR.strings.action_mark_as_read)
    val markUnreadLabel = stringResource(MR.strings.action_mark_as_unread)
    val downloadLabel = stringResource(MR.strings.action_download)
    val deleteLabel = stringResource(MR.strings.action_delete)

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
        if (selected.fastAny { !it.update.read }) {
            add(
                UpdatesBarAction(
                    title = markReadLabel,
                    icon = MaterialSymbols.Rounded.DoneAll,
                    onClick = { onMultiMarkAsReadClicked(selected, true) },
                ),
            )
        }
        if (selected.fastAny { it.update.read || it.update.lastPageRead > 0L }) {
            add(
                UpdatesBarAction(
                    title = markUnreadLabel,
                    icon = MaterialSymbols.Rounded.RemoveDone,
                    onClick = { onMultiMarkAsReadClicked(selected, false) },
                ),
            )
        }
        if (selected.fastAny { it.downloadStateProvider() != MangaDownload.State.DOWNLOADED }) {
            add(
                UpdatesBarAction(
                    title = downloadLabel,
                    icon = MaterialSymbols.Rounded.Download,
                    onClick = { onDownloadChapter(selected, ChapterDownloadAction.START) },
                ),
            )
        }
        if (selected.fastAny { it.downloadStateProvider() == MangaDownload.State.DOWNLOADED }) {
            add(
                UpdatesBarAction(
                    title = deleteLabel,
                    icon = MaterialSymbols.Rounded.Delete,
                    onClick = { onMultiDeleteClicked(selected) },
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

sealed interface MangaUpdatesUiModel {
    data class Header(val date: LocalDate) : MangaUpdatesUiModel
    data class Item(val item: MangaUpdatesItem) : MangaUpdatesUiModel
}
