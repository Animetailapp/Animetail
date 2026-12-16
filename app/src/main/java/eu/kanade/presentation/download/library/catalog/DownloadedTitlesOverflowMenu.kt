package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The catalog's more actions. [castConnected] is null when cast is off or the media can't be cast, which hides
 * [onCast]: it picks a device, or opens the controls of the connected one.
 */
@Composable
internal fun DownloadedTitlesOverflowMenu(
    castConnected: Boolean?,
    onCast: () -> Unit,
    refreshEnabled: Boolean,
    selectAllEnabled: Boolean,
    deleteAllEnabled: Boolean,
    onRefresh: () -> Unit,
    onSelectAll: () -> Unit,
    onDeleteAll: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Outlined.MoreVert, stringResource(TLMR.strings.downloads_more_actions))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (castConnected != null) {
                DropdownMenuItem(
                    text = {
                        val label = if (castConnected) {
                            TLMR.strings.pref_cast_controls
                        } else {
                            TLMR.strings.downloads_cast_connect
                        }
                        Text(stringResource(label))
                    },
                    leadingIcon = {
                        Icon(
                            if (castConnected) Icons.Outlined.CastConnected else Icons.Outlined.Cast,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onCast()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(TLMR.strings.downloads_library_refresh)) },
                leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                enabled = refreshEnabled,
                onClick = {
                    expanded = false
                    onRefresh()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_select_all)) },
                leadingIcon = { Icon(Icons.Outlined.SelectAll, contentDescription = null) },
                enabled = selectAllEnabled,
                onClick = {
                    expanded = false
                    onSelectAll()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(TLMR.strings.downloads_delete_all)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                enabled = deleteAllEnabled,
                onClick = {
                    expanded = false
                    onDeleteAll()
                },
            )
        }
    }
}
