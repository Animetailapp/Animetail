package eu.kanade.presentation.library.anime

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import eu.kanade.presentation.library.components.LibraryGroupHeader
import eu.kanade.presentation.library.components.LibraryListRow

/**
 * Desktop counterpart of Android `AnimeLibraryList.kt`.
 */
@Composable
fun AnimeLibraryList(
    groups: List<LibraryGroup>,
    showHeaders: Boolean,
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
    val listState = rememberLazyListState()
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            groups.forEach { group ->
                if (showHeaders) {
                    item(key = "hdr_${group.key}") {
                        LibraryGroupHeader(label = group.label, count = group.entries.size)
                    }
                }
                items(group.entries, key = { "${group.key}_${it.id}" }) { entry ->
                    LibraryListRow(
                        entry = entry,
                        sourceName = sourceNameResolver(entry),
                        sourceLang = sourceLangMap[entry.sourceId].orEmpty(),
                        downloadedCount = downloadedCounts[entry.id] ?: 0,
                        nextAiringMillis = SmartUpdateSchedule.normalizeEpochMillis(airingTimesMillis[entry.id] ?: 0L),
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
        DesktopVerticalScrollbar(listState)
    }
}
