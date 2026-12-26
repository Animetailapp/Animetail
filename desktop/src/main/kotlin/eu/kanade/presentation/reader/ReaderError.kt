package eu.kanade.presentation.reader

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.EmptyState

@Composable
fun ReaderError(message: String) {
    EmptyState(
        title = stringRes("transition_pages_error", "Failed to load pages", ""),
        subtitle = message,
    )
}
