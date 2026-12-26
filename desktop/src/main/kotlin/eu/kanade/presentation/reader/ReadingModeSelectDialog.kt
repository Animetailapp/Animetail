package eu.kanade.presentation.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.reader.components.ModeSelectionDialog

@Composable
fun ReadingModeSelectButton(
    expanded: Boolean,
    selectedMode: ReaderMode,
    onExpandedChange: (Boolean) -> Unit,
    onSelectMode: (ReaderMode) -> Unit,
) {
    Box {
        Button(onClick = { onExpandedChange(true) }) {
            Text(selectedMode.localizedLabel(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            ReaderMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = {
                        Text(
                            mode.localizedLabel(),
                            fontWeight = if (mode == selectedMode) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        onSelectMode(mode)
                        onExpandedChange(false)
                    },
                )
            }
        }
    }
}


@Composable
fun ReadingModeSelectDialog(
    selectedMode: ReaderMode,
    onSelectMode: (ReaderMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val labels = ReaderMode.entries.associateWith { it.localizedLabel() }
    ModeSelectionDialog(
        title = stringRes("viewer", "Reading mode"),
        options = ReaderMode.entries,
        selected = selectedMode,
        labelOf = { labels[it].orEmpty() },
        onSelect = onSelectMode,
        onDismiss = onDismiss,
    )
}
