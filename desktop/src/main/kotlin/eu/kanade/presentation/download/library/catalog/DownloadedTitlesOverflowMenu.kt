package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes

@Composable
fun DownloadedTitlesOverflowMenu(
    onRefresh: () -> Unit,
    onOpenStorage: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringRes("action_menu_overflow_description", "More"))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringRes("action_webview_refresh", "Refresh")) },
                onClick = {
                    expanded = false
                    onRefresh()
                },
            )
            DropdownMenuItem(
                text = { Text(stringRes("pref_storage_usage", "Storage")) },
                onClick = {
                    expanded = false
                    onOpenStorage()
                },
            )
            DropdownMenuItem(
                text = { Text(stringRes("delete_downloaded", "Delete all")) },
                onClick = {
                    expanded = false
                    onClearAll()
                },
            )
        }
    }
}
