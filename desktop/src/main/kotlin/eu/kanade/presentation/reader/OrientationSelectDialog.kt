package eu.kanade.presentation.reader

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.reader.components.ModeSelectionDialog

enum class DesktopReaderOrientation(val id: String, val fallbackLabel: String) {
    DEFAULT("DEFAULT", "Default"),
    LANDSCAPE("LANDSCAPE", "Landscape"),
    PORTRAIT("PORTRAIT", "Portrait"),
    FREE("FREE", "Free"),
}

@Composable
fun OrientationSelectDialog(
    selected: DesktopReaderOrientation,
    onSelect: (DesktopReaderOrientation) -> Unit,
    onDismiss: () -> Unit,
) {
    ModeSelectionDialog(
        title = stringRes("pref_rotation_type", "Orientation"),
        options = DesktopReaderOrientation.entries,
        selected = selected,
        labelOf = { it.fallbackLabel },
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}
