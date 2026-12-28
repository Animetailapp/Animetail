package eu.kanade.presentation.library.anime

import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.SmartUpdateSchedule
import eu.kanade.presentation.library.components.CommonAnimeGridItem
import eu.kanade.presentation.library.components.LazyLibraryGrid
import eu.kanade.presentation.library.components.LibraryGridCard
import eu.kanade.presentation.library.components.LibraryGroupHeader

/**
 * Desktop counterpart of Android `AnimeLibraryCompactGrid.kt` (also handles cover-only grid).
 */
@Composable
fun AnimeLibraryCompactGrid(
    groups: List<LibraryGroup>,
    showHeaders: Boolean,
    columns: Int,
    displayMode: LibraryDisplayMode,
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
    LazyLibraryGrid(columns = columns) {
        groups.forEach { group ->
            if (showHeaders) {
                item(
                    key = "hdr_${group.key}",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    LibraryGroupHeader(label = group.label, count = group.entries.size)
                }
            }
            items(group.entries, key = { "${group.key}_${it.id}" }) { entry ->
                CommonAnimeGridItem(
                    entry = entry,
                    sourceName = sourceNameResolver(entry),
                    sourceLang = sourceLangMap[entry.sourceId].orEmpty(),
                    downloadedCount = downloadedCounts[entry.id] ?: 0,
                    nextAiringMillis = SmartUpdateSchedule.normalizeEpochMillis(airingTimesMillis[entry.id] ?: 0L),
                    displayMode = displayMode,
                    settings = settings,
                    selectionMode = selectionMode,
                    isSelected = entry.id in selectedIds,
                    onClick = { onClick(entry) },
                    onLongClick = { onLongClick(entry) },
                    onContinue = { onContinue(entry) },
                    onOpenCategories = { onOpenCategories(entry) },
                    onMarkAllSeen = { onMarkAllSeen(entry) },
                    onMarkAllUnseen = { onMarkAllUnseen(entry) },
                    onDownloadNext5 = { onDownloadNext5(entry) },
                    onMigrate = { onMigrate(entry) },
                    onRemoveFromLibrary = { onRemoveFromLibrary(entry) },
                )
            }
        }
    }
}
