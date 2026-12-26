package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes

/**
 * Desktop port of Android `LibraryOverflowMenu.kt` with Update library, Update category,
 * Check everything now, Sync library, Random entry, Select, Add/Edit categories, and Hidden/Secret toggle.
 */
@Composable
fun LibraryOverflowMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    isUpdating: Boolean,
    categoryName: String?,
    showCheckEveryEntry: Boolean,
    showSyncLibrary: Boolean,
    hiddenUnlocked: Boolean,
    onUpdateLibrary: () -> Unit,
    onStopUpdate: () -> Unit,
    onUpdateCategory: () -> Unit,
    onCheckEveryEntry: () -> Unit,
    onSyncLibrary: () -> Unit,
    onOpenRandomEntry: () -> Unit,
    onEnterSelection: () -> Unit,
    onAddCategory: () -> Unit,
    onEditCategories: () -> Unit,
    onToggleHidden: () -> Unit,
) {
    val strings = LocalStrings.current
    Box {
        IconButton(onClick = { onExpandedChange(true) }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringRes("action_menu", "Menu"))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        if (isUpdating) {
                            stringRes("action_cancel", "Cancel")
                        } else {
                            stringRes("action_update_library", "Update library")
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        if (isUpdating) Icons.Default.Stop else Icons.Default.Refresh,
                        contentDescription = null,
                    )
                },
                onClick = {
                    onExpandedChange(false)
                    if (isUpdating) onStopUpdate() else onUpdateLibrary()
                },
            )
            if (categoryName != null && !isUpdating) {
                DropdownMenuItem(
                    text = {
                        Text(
                            strings.getOrDefault(
                                "library_menu_update_category",
                                "Update \"%1\$s\"",
                                categoryName,
                            ),
                        )
                    },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null) },
                    onClick = {
                        onExpandedChange(false)
                        onUpdateCategory()
                    },
                )
            }
            if (!isUpdating && showCheckEveryEntry) {
                DropdownMenuItem(
                    text = { Text(stringRes("library_menu_check_every_entry", "Check everything now")) },
                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                    onClick = {
                        onExpandedChange(false)
                        onCheckEveryEntry()
                    },
                )
            }
            if (showSyncLibrary) {
                DropdownMenuItem(
                    text = { Text(stringRes("sync_library", "Sync library")) },
                    leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
                    onClick = {
                        onExpandedChange(false)
                        onSyncLibrary()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringRes("action_open_random_manga", "Open random entry")) },
                leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null) },
                onClick = {
                    onExpandedChange(false)
                    onOpenRandomEntry()
                },
            )
            DropdownMenuItem(
                text = { Text(stringRes("action_select_all", "Select")) },
                leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null) },
                onClick = {
                    onExpandedChange(false)
                    onEnterSelection()
                },
            )
            DropdownMenuItem(
                text = { Text(stringRes("action_add_category", "Add category")) },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                onClick = {
                    onExpandedChange(false)
                    onAddCategory()
                },
            )
            DropdownMenuItem(
                text = { Text(stringRes("action_edit_categories", "Edit categories")) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null) },
                onClick = {
                    onExpandedChange(false)
                    onEditCategories()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (hiddenUnlocked) {
                            stringRes("desktop_hide_categories", "Hide hidden categories")
                        } else {
                            stringRes("desktop_show_categories", "Show hidden categories")
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        if (hiddenUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = null,
                    )
                },
                onClick = {
                    onExpandedChange(false)
                    onToggleHidden()
                },
            )
        }
    }
}
