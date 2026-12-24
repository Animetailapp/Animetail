package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.Refresh
import mihon.icons.materialsymbols.rounded.Sync
import mihon.icons.materialsymbols.rounded.TravelExplore
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The library's overflow menu. Every action says what it covers, since updating the library and
 * updating a category only differ in how much they check.
 *
 * @param categoryName the open tab, or null when there is only one: updating it would then be the
 * same as updating the library.
 * @param onCheckEveryEntry updates the library without skipping the entries not predicted to
 * release today; null when updates don't skip them.
 * @param onSyncLibrary null when no sync service is set up, as syncing would do nothing.
 */
@Composable
internal fun LibraryOverflowMenu(
    categoryName: String?,
    onUpdateLibrary: () -> Unit,
    onUpdateCategory: () -> Unit,
    onCheckEveryEntry: (() -> Unit)?,
    onSyncLibrary: (() -> Unit)?,
    onReindexDownloads: () -> Unit,
    onOpenRandomEntry: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    fun close(action: () -> Unit): () -> Unit = {
        expanded = false
        action()
    }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = MaterialSymbols.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.action_menu_overflow_description),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            LibraryOverflowMenuItem(
                icon = MaterialSymbols.Rounded.Refresh,
                title = stringResource(MR.strings.action_update_library),
                summary = stringResource(TLMR.strings.library_menu_update_library_summary),
                onClick = close(onUpdateLibrary),
            )
            if (categoryName != null) {
                LibraryOverflowMenuItem(
                    icon = MaterialSymbols.AutoMirroredRounded.Label,
                    title = stringResource(TLMR.strings.library_menu_update_category, categoryName),
                    summary = stringResource(TLMR.strings.library_menu_update_category_summary),
                    onClick = close(onUpdateCategory),
                )
            }
            if (onCheckEveryEntry != null) {
                LibraryOverflowMenuItem(
                    icon = MaterialSymbols.Rounded.TravelExplore,
                    title = stringResource(TLMR.strings.library_menu_check_every_entry),
                    summary = stringResource(TLMR.strings.library_menu_check_every_entry_summary),
                    onClick = close(onCheckEveryEntry),
                )
            }
            HorizontalDivider()
            if (onSyncLibrary != null) {
                LibraryOverflowMenuItem(
                    icon = MaterialSymbols.Rounded.Sync,
                    title = stringResource(TLMR.strings.sync_library),
                    summary = stringResource(TLMR.strings.library_menu_sync_summary),
                    onClick = close(onSyncLibrary),
                )
            }
            LibraryOverflowMenuItem(
                icon = Icons.Outlined.FolderOpen,
                title = stringResource(MR.strings.pref_invalidate_download_cache),
                summary = stringResource(TLMR.strings.library_menu_reindex_downloads_summary),
                onClick = close(onReindexDownloads),
            )
            LibraryOverflowMenuItem(
                icon = Icons.Outlined.Shuffle,
                title = stringResource(MR.strings.action_open_random_manga),
                summary = stringResource(TLMR.strings.library_menu_random_summary),
                onClick = close(onOpenRandomEntry),
            )
        }
    }
}
