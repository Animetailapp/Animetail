package eu.kanade.presentation.library.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.data.MediaEntry
import eu.kanade.presentation.library.anime.AnimeLibraryCompactGrid
import eu.kanade.presentation.library.anime.LibraryGroup

/**
 * Desktop counterpart of Android `MangaLibraryCompactGrid.kt`.
 */
@Composable
fun MangaLibraryCompactGrid(
    groups: List<LibraryGroup>,
    showHeaders: Boolean,
    columns: Int,
    displayMode: LibraryDisplayMode,
    settings: AppSettings,
    sourceNameResolver: (MediaEntry) -> String,
    sourceLangMap: Map<Long, String>,
    downloadedCounts: Map<Long, Int>,
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    onClick: (MediaEntry) -> Unit,
    onLongClick: (MediaEntry) -> Unit,
    onContinue: (MediaEntry) -> Unit,
    onOpenCategories: (MediaEntry) -> Unit,
    onMarkAllRead: (MediaEntry) -> Unit,
    onMarkAllUnread: (MediaEntry) -> Unit,
    onDownloadNext5: (MediaEntry) -> Unit,
    onMigrate: (MediaEntry) -> Unit,
    onRemoveFromLibrary: (MediaEntry) -> Unit,
) {
    AnimeLibraryCompactGrid(
        groups = groups,
        showHeaders = showHeaders,
        columns = columns,
        displayMode = displayMode,
        settings = settings,
        sourceNameResolver = sourceNameResolver,
        sourceLangMap = sourceLangMap,
        downloadedCounts = downloadedCounts,
        airingTimesMillis = emptyMap(),
        selectionMode = selectionMode,
        selectedIds = selectedIds,
        onClick = onClick,
        onLongClick = onLongClick,
        onContinue = onContinue,
        onOpenCategories = onOpenCategories,
        onMarkAllSeen = onMarkAllRead,
        onMarkAllUnseen = onMarkAllUnread,
        onDownloadNext5 = onDownloadNext5,
        onMigrate = onMigrate,
        onRemoveFromLibrary = onRemoveFromLibrary,
    )
}
