package eu.kanade.presentation.history.components.compact

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun AddToLibraryButton(onClick: () -> Unit) {
    HistoryQuickAction(Icons.Outlined.FavoriteBorder, stringResource(MR.strings.add_to_library), onClick)
}

@Composable
internal fun RemoveEpisodeButton(onClick: () -> Unit) {
    HistoryQuickAction(Icons.Outlined.Delete, stringResource(MR.strings.history_remove_entry), onClick)
}

@Composable
private fun HistoryQuickAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
