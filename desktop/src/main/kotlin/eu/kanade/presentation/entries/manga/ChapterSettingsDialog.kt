package eu.kanade.presentation.entries.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import eu.kanade.presentation.entries.anime.DetailDisplayMode
import eu.kanade.presentation.entries.anime.DetailSettingsDialog
import eu.kanade.presentation.entries.anime.DetailSortMode
import eu.kanade.presentation.entries.anime.DetailTriState

@Composable
fun ChapterSettingsDialog(
    downloadedOnly: Boolean,
    filterDownloaded: DetailTriState,
    filterUnread: DetailTriState,
    filterBookmarked: DetailTriState,
    availableScanlators: List<String>,
    selectedScanlator: String?,
    sortMode: DetailSortMode,
    sortAscending: Boolean,
    displayMode: DetailDisplayMode,
    onFilterDownloadedChange: (DetailTriState) -> Unit,
    onFilterUnreadChange: (DetailTriState) -> Unit,
    onFilterBookmarkedChange: (DetailTriState) -> Unit,
    onScanlatorChange: (String?) -> Unit,
    onResetFilters: () -> Unit,
    onSortSelected: (DetailSortMode) -> Unit,
    onDisplayModeChange: (DetailDisplayMode) -> Unit,
    onSetAsDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    DetailSettingsDialog(
        mediaType = MediaType.MANGA,
        downloadedOnly = downloadedOnly,
        filterDownloaded = filterDownloaded,
        filterUnseen = filterUnread,
        filterBookmarked = filterBookmarked,
        filterFiller = DetailTriState.OFF,
        availableScanlators = availableScanlators,
        selectedScanlator = selectedScanlator,
        sortMode = sortMode,
        sortAscending = sortAscending,
        displayMode = displayMode,
        showPreviews = false,
        showSummaries = false,
        onFilterDownloadedChange = onFilterDownloadedChange,
        onFilterUnseenChange = onFilterUnreadChange,
        onFilterBookmarkedChange = onFilterBookmarkedChange,
        onFilterFillerChange = {},
        onScanlatorChange = onScanlatorChange,
        onResetFilters = onResetFilters,
        onSortSelected = onSortSelected,
        onDisplayModeChange = onDisplayModeChange,
        onShowPreviewsChange = {},
        onShowSummariesChange = {},
        onSetAsDefault = onSetAsDefault,
        onDismiss = onDismiss,
    )
}
