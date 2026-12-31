package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.components.material.padding

/** @param action what a tap on it does, when [onClick] is there. */
@Composable
internal fun FactTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val content = @Composable {
        Column(
            modifier = Modifier.padding(MaterialTheme.padding.mediumSmall),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, Modifier.size(16.dp), tint = colors.primary)
                Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (action != null) Text(action, style = MaterialTheme.typography.labelLarge, color = colors.primary)
        }
    }
    val merged = modifier.semantics(mergeDescendants = true) {}
    if (onClick == null) {
        Surface(merged, shape = MaterialTheme.shapes.large, color = colors.surface) { content() }
    } else {
        Surface(onClick, merged, shape = MaterialTheme.shapes.large, color = colors.surface) { content() }
    }
}
