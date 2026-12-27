package eu.kanade.presentation.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Covers the artwork of a selected title with a check. */
@Composable
internal fun BoxScope.HistorySelectedMark() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.matchParentSize().background(colors.primary.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimary)
    }
}
