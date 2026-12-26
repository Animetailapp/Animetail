package eu.kanade.presentation.library.components

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.data.MediaEntry

/**
 * Desktop counterpart of Android `CommonAnimeItem.kt` delegating to [LibraryGridCard] / [LibraryListRow].
 */
@Composable
fun CommonAnimeGridItem(
    entry: MediaEntry,
    sourceName: String,
    sourceLang: String,
    downloadedCount: Int,
    nextAiringMillis: Long,
    displayMode: LibraryDisplayMode,
    settings: AppSettings,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onContinue: () -> Unit,
    onOpenCategories: () -> Unit,
    onMarkAllSeen: () -> Unit,
    onMarkAllUnseen: () -> Unit,
    onDownloadNext5: () -> Unit,
    onMigrate: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
) {
    LibraryGridCard(
        entry = entry,
        sourceName = sourceName,
        sourceLang = sourceLang,
        downloadedCount = downloadedCount,
        nextAiringMillis = nextAiringMillis,
        displayMode = displayMode,
        settings = settings,
        selectionMode = selectionMode,
        isSelected = isSelected,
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
