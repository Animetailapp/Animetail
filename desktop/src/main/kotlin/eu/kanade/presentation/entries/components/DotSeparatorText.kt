package eu.kanade.presentation.entries.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun EntryDotSeparator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
) {
    Text(
        text = " • ",
        color = color,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier.padding(horizontal = 2.dp),
    )
}
