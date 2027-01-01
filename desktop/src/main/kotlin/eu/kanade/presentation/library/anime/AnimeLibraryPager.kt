package eu.kanade.presentation.library.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.data.MediaEntry

/**
 * Desktop counterpart of Android `AnimeLibraryPager.kt` selecting grid or list view by [displayMode].
 */
@Composable
fun AnimeLibraryPager(
    displayMode: LibraryDisplayMode,
    groups: List<LibraryGroup>,
    showHeaders: Boolean,
    columns: Int,
    settings: AppSettings,
    sourceNameResolver: (MediaEntry) -> String,
    sourceLangMap: Map<Long, String>,
    downloadedCounts: Map<Long, Int>,
    airingTimesMillis: Map<Long, Long>,
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    onClick: (MediaEntry) -> Unit,
    onLongClick: (MediaEntry) -> Unit,
    onContinue: (MediaEntry) -> Unit,
    onOpenCategories: (MediaEntry) -> Unit,
    onMarkAllSeen: (MediaEntry) -> Unit,
    onMarkAllUnseen: (MediaEntry) -> Unit,
    onDownloadNext5: (MediaEntry) -> Unit,
    onMigrate: (MediaEntry) -> Unit,
    onRemoveFromLibrary: (MediaEntry) -> Unit,
) {
    when (displayMode) {
        LibraryDisplayMode.LIST -> AnimeLibraryList(
            groups = groups,
            showHeaders = showHeaders,
            settings = settings,
            sourceNameResolver = sourceNameResolver,
            sourceLangMap = sourceLangMap,
            downloadedCounts = downloadedCounts,
            airingTimesMillis = airingTimesMillis,
            selectionMode = selectionMode,
            selectedIds = selectedIds,
            onClick = onClick,
            onLongClick = onLongClick,
            onContinue = onContinue,
            onOpenCategories = onOpenCategories,
            onMarkAllSeen = onMarkAllSeen,
            onMarkAllUnseen = onMarkAllUnseen,
            onDownloadNext5 = onDownloadNext5,
            onMigrate = onMigrate,
            onRemoveFromLibrary = onRemoveFromLibrary,
        )

        LibraryDisplayMode.COMFORTABLE_GRID -> AnimeLibraryComfortableGrid(
            groups = groups,
            showHeaders = showHeaders,
            columns = columns,
            settings = settings,
            sourceNameResolver = sourceNameResolver,
            sourceLangMap = sourceLangMap,
            downloadedCounts = downloadedCounts,
            airingTimesMillis = airingTimesMillis,
            selectionMode = selectionMode,
            selectedIds = selectedIds,
            onClick = onClick,
            onLongClick = onLongClick,
            onContinue = onContinue,
            onOpenCategories = onOpenCategories,
            onMarkAllSeen = onMarkAllSeen,
            onMarkAllUnseen = onMarkAllUnseen,
            onDownloadNext5 = onDownloadNext5,
            onMigrate = onMigrate,
            onRemoveFromLibrary = onRemoveFromLibrary,
        )

        else -> AnimeLibraryCompactGrid(
            groups = groups,
            showHeaders = showHeaders,
            columns = columns,
            displayMode = displayMode,
            settings = settings,
            sourceNameResolver = sourceNameResolver,
            sourceLangMap = sourceLangMap,
            downloadedCounts = downloadedCounts,
            airingTimesMillis = airingTimesMillis,
            selectionMode = selectionMode,
            selectedIds = selectedIds,
            onClick = onClick,
            onLongClick = onLongClick,
            onContinue = onContinue,
            onOpenCategories = onOpenCategories,
            onMarkAllSeen = onMarkAllSeen,
            onMarkAllUnseen = onMarkAllUnseen,
            onDownloadNext5 = onDownloadNext5,
            onMigrate = onMigrate,
            onRemoveFromLibrary = onRemoveFromLibrary,
        )
    }
}
